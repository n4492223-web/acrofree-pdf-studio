package com.acrofree.pdfstudio.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest

class LockManager(context: Context) {
    private val prefs = context.getSharedPreferences("acrofree_security", Context.MODE_PRIVATE)

    // Edit & Save Lock
    fun isEditLockEnabled(): Boolean = prefs.getBoolean("edit_lock_enabled", false) && hasEditPin()
    fun hasEditPin(): Boolean = !prefs.getString("edit_pin_hash", null).isNullOrEmpty()
    fun setEditPin(pin: String) {
        prefs.edit()
            .putString("edit_pin_hash", sha256("acro_edit_" + pin))
            .putBoolean("edit_lock_enabled", true)
            .apply()
    }
    fun verifyEditPin(pin: String): Boolean =
        prefs.getString("edit_pin_hash", null) == sha256("acro_edit_" + pin)
    fun disableEditLock() {
        prefs.edit().putBoolean("edit_lock_enabled", false).apply()
    }

    // Separate BOSS Mode Vault Lock
    fun hasVaultPin(): Boolean = !prefs.getString("vault_pin_hash", null).isNullOrEmpty()
    fun setVaultPin(pin: String) {
        prefs.edit().putString("vault_pin_hash", sha256("acro_vault_" + pin)).apply()
    }
    fun verifyVaultPin(pin: String): Boolean =
        prefs.getString("vault_pin_hash", null) == sha256("acro_vault_" + pin)

    fun canUseBiometrics(context: Context): Boolean {
        return try {
            val bm = BiometricManager.from(context)
            bm.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Throwable) {
            false
        }
    }

    fun promptBiometric(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            if (activity.isFinishing || activity.isDestroyed) {
                onError("Use 4-Digit PIN")
                return
            }
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        runCatching { onSuccess() }
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        runCatching { onError(errString.toString()) }
                    }
                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                    }
                }
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText("Use 4-Digit PIN")
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
                .build()
            prompt.authenticate(info)
        } catch (t: Throwable) {
            runCatching { onError("Biometric unavailable — enter your 4-Digit PIN") }
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
