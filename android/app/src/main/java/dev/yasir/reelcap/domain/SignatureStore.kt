package dev.yasir.reelcap.domain

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Loads the bundled community signatures once, falling back to built-ins. */
@Singleton
class SignatureStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val signatures: List<AppSignature> by lazy { load() }

    private fun load(): List<AppSignature> = try {
        val json = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        SignatureParser.parse(json)
    } catch (e: Exception) {
        Log.w(TAG, "Using built-in signatures: ${e.message}")
        DefaultSignatures.ALL
    }

    companion object {
        const val ASSET_NAME = "app-signatures.json"
        private const val TAG = "SignatureStore"
    }
}
