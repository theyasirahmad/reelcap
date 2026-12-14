package dev.yasir.reelcap.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import dev.yasir.reelcap.data.db.LimitsRepository
import javax.inject.Inject
import dev.yasir.reelcap.data.model.BlockedDomain
import kotlinx.coroutines.*
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

/**
 * On-device VPN that intercepts DNS queries (UDP port 53) and returns
 * NXDOMAIN for blocked social media domains. No traffic leaves the device.
 *
 * Architecture:
 *   App DNS query → tun interface → ReelcapVpnService
 *     ├── Blocked domain? → synthesise NXDOMAIN response (no network)
 *     └── Allowed domain? → forward to real DNS (8.8.8.8) and relay response
 */
@AndroidEntryPoint
class ReelcapVpnService : VpnService() {

    @Inject lateinit var repository: LimitsRepository

    private var vpnInterface: ParcelFileDescriptor? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var blockedDomains = setOf<String>()

    companion object {
        private const val TAG     = "FocusVPN"
        private const val DNS_IP  = "8.8.8.8"
        private const val DNS_PORT = 53
        const val ACTION_START    = "VPN_START"
        const val ACTION_STOP     = "VPN_STOP"

        @Volatile var isRunning = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, ReelcapVpnService::class.java).apply { action = ACTION_START }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ReelcapVpnService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopVpn(); return START_NOT_STICKY }
            else        -> startVpn()
        }
        return START_STICKY
    }

    private fun startVpn() {
        Log.d(TAG, "Starting VPN DNS filter")

        // Load blocked domains from DB
        scope.launch {
            val domains = repository.getActiveBlockedDomains()
            blockedDomains = buildDomainSet(domains)
            Log.d(TAG, "Blocking ${blockedDomains.size} domain entries")
        }

        // Build the TUN interface
        vpnInterface = Builder()
            .addAddress("10.0.0.2", 32)
            .addDnsServer("10.0.0.1")        // fake DNS that we intercept
            .addRoute("10.0.0.0", 24)
            .setMtu(1500)
            .setSession(getString(dev.yasir.reelcap.R.string.app_name))
            .setBlocking(true)
            .establish()

        vpnInterface?.let { tun ->
            isRunning = true
            scope.launch { runDnsProxy(tun) }
        }
    }

    private fun buildDomainSet(domains: List<BlockedDomain>): Set<String> {
        val result = mutableSetOf<String>()
        for (d in domains) {
            result.add(d.domain.lowercase())
            if (d.isWildcard) result.add(".${d.domain.lowercase()}")
        }
        return result
    }

    private suspend fun runDnsProxy(tun: ParcelFileDescriptor) = withContext(Dispatchers.IO) {
        val input  = FileInputStream(tun.fileDescriptor)
        val output = FileOutputStream(tun.fileDescriptor)
        val buf    = ByteArray(4096)

        while (isActive) {
            try {
                val len = input.read(buf)
                if (len <= 0) continue

                val packet = ByteBuffer.wrap(buf, 0, len)

                // Parse enough of the IP+UDP header to find DNS queries
                val ipVersion = (buf[0].toInt() shr 4) and 0xF
                if (ipVersion != 4) continue // IPv4 only for now

                val ipHeaderLen = (buf[0].toInt() and 0xF) * 4
                val protocol    = buf[9].toInt() and 0xFF
                if (protocol != 17) continue // UDP only

                val srcPort = ((buf[ipHeaderLen].toInt() and 0xFF) shl 8) or
                              (buf[ipHeaderLen + 1].toInt() and 0xFF)
                val dstPort = ((buf[ipHeaderLen + 2].toInt() and 0xFF) shl 8) or
                              (buf[ipHeaderLen + 3].toInt() and 0xFF)

                // Only intercept outbound DNS (dst port 53)
                if (dstPort != DNS_PORT) continue

                val udpPayloadStart = ipHeaderLen + 8
                val udpPayload = buf.copyOfRange(udpPayloadStart, len)

                val queriedDomain = extractDomainFromDns(udpPayload) ?: continue

                val response: ByteArray? = if (isBlocked(queriedDomain)) {
                    Log.d(TAG, "BLOCKED: $queriedDomain")
                    buildNxDomainResponse(udpPayload)
                } else {
                    // Forward to real DNS and get response
                    forwardDns(udpPayload)
                }

                if (response != null) {
                    // Wrap in UDP+IP packet and write back to tun
                    val reply = wrapDnsResponse(buf, ipHeaderLen, response)
                    output.write(reply)
                }

            } catch (e: Exception) {
                if (isActive) Log.e(TAG, "DNS proxy error: ${e.message}")
            }
        }
    }

    private fun isBlocked(domain: String): Boolean {
        val lower = domain.lowercase().trimEnd('.')
        // Exact match
        if (lower in blockedDomains) return true
        // Subdomain match — check if any blocked entry is a suffix
        var dot = lower.indexOf('.')
        while (dot != -1) {
            val suffix = lower.substring(dot) // ".facebook.com"
            if (suffix in blockedDomains) return true
            dot = lower.indexOf('.', dot + 1)
        }
        return false
    }

    private fun extractDomainFromDns(payload: ByteArray): String? {
        return try {
            // DNS query starts at byte 12 (after the 12-byte DNS header)
            var offset = 12
            val sb = StringBuilder()
            while (offset < payload.size) {
                val labelLen = payload[offset].toInt() and 0xFF
                if (labelLen == 0) break
                if (sb.isNotEmpty()) sb.append('.')
                val label = String(payload, offset + 1, labelLen)
                sb.append(label)
                offset += labelLen + 1
            }
            sb.toString().ifEmpty { null }
        } catch (e: Exception) { null }
    }

    private fun buildNxDomainResponse(query: ByteArray): ByteArray {
        // Copy query and flip QR bit, set RCODE=3 (NXDOMAIN), zero out answers
        val response = query.copyOf()
        // Byte 2: QR=1, Opcode=0, AA=0, TC=0, RD=1
        response[2] = (response[2].toInt() or 0x80).toByte()
        // Byte 3: RA=1, RCODE=3
        response[3] = (response[3].toInt() and 0xF0.inv() or 0x83).toByte()
        // Zero answer, authority, additional counts
        response[6] = 0; response[7] = 0
        response[8] = 0; response[9] = 0
        response[10] = 0; response[11] = 0
        return response
    }

    private fun forwardDns(query: ByteArray): ByteArray? {
        return try {
            val socket = DatagramSocket()
            socket.soTimeout = 3000
            val dnsAddr = InetAddress.getByName(DNS_IP)
            val sendPkt = DatagramPacket(query, query.size, dnsAddr, DNS_PORT)
            socket.send(sendPkt)
            val recvBuf = ByteArray(4096)
            val recvPkt = DatagramPacket(recvBuf, recvBuf.size)
            socket.receive(recvPkt)
            socket.close()
            recvBuf.copyOf(recvPkt.length)
        } catch (e: Exception) { null }
    }

    private fun wrapDnsResponse(
        originalPacket: ByteArray,
        ipHeaderLen: Int,
        dnsPayload: ByteArray
    ): ByteArray {
        // Swap src/dst IP and src/dst port, set correct lengths
        val totalLen = ipHeaderLen + 8 + dnsPayload.size
        val pkt = ByteArray(totalLen)

        // Copy original IP header
        System.arraycopy(originalPacket, 0, pkt, 0, ipHeaderLen)

        // Swap src and dst IP
        for (i in 0..3) {
            pkt[12 + i] = originalPacket[16 + i]
            pkt[16 + i] = originalPacket[12 + i]
        }

        // Update total length in IP header
        pkt[2] = (totalLen shr 8).toByte()
        pkt[3] = (totalLen and 0xFF).toByte()
        pkt[8] = 64 // TTL

        // UDP header: swap ports
        pkt[ipHeaderLen]     = originalPacket[ipHeaderLen + 2]
        pkt[ipHeaderLen + 1] = originalPacket[ipHeaderLen + 3]
        pkt[ipHeaderLen + 2] = originalPacket[ipHeaderLen]
        pkt[ipHeaderLen + 3] = originalPacket[ipHeaderLen + 1]

        val udpLen = 8 + dnsPayload.size
        pkt[ipHeaderLen + 4] = (udpLen shr 8).toByte()
        pkt[ipHeaderLen + 5] = (udpLen and 0xFF).toByte()
        pkt[ipHeaderLen + 6] = 0 // checksum (optional for local)
        pkt[ipHeaderLen + 7] = 0

        // DNS payload
        System.arraycopy(dnsPayload, 0, pkt, ipHeaderLen + 8, dnsPayload.size)
        return pkt
    }

    private fun stopVpn() {
        scope.cancel()
        vpnInterface?.close()
        vpnInterface = null
        isRunning = false
        stopSelf()
        Log.d(TAG, "VPN stopped")
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }
}
