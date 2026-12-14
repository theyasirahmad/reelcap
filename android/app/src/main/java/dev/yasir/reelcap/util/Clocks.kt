package dev.yasir.reelcap.util

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/** Time sources, behind one seam so cooldown logic stays testable. */
interface DeviceClock {
    fun elapsedRealtime(): Long
    fun wallClock(): Long
    /** Increments on every boot; -1 if unavailable. */
    fun bootCount(): Int
}

@Singleton
class SystemDeviceClock @Inject constructor(
    @ApplicationContext private val context: Context,
) : DeviceClock {
    override fun elapsedRealtime(): Long = SystemClock.elapsedRealtime()
    override fun wallClock(): Long = System.currentTimeMillis()
    override fun bootCount(): Int =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
}

/** Emits today's date key now and again whenever the day changes. */
fun todayKeyFlow(pollMs: Long = 30_000L): Flow<String> = flow {
    while (true) {
        emit(DateUtil.todayKey())
        delay(pollMs)
    }
}.distinctUntilChanged()

/**
 * Salted PBKDF2 for the optional lock PIN. The PIN is a self-control speed bump,
 * not a security boundary, but it still shouldn't sit in the DB as an unsalted hash.
 */
object PinHasher {
    private const val ITERATIONS = 20_000
    private const val KEY_BITS = 256

    fun hash(pin: String, salt: ByteArray = randomSalt()): String {
        val key = derive(pin, salt)
        val enc = Base64.getEncoder()
        return "pbkdf2:${enc.encodeToString(salt)}:${enc.encodeToString(key)}"
    }

    fun verify(pin: String, stored: String): Boolean {
        val parts = stored.split(':')
        if (parts.size != 3 || parts[0] != "pbkdf2") return false
        val dec = Base64.getDecoder()
        val salt = runCatching { dec.decode(parts[1]) }.getOrNull() ?: return false
        val expected = runCatching { dec.decode(parts[2]) }.getOrNull() ?: return false
        val actual = derive(pin, salt)
        return java.security.MessageDigest.isEqual(expected, actual)
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun randomSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }
}
