package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class DeviceSecurityStatus(
    val deviceDisplayName: String,
    val isHardwareKeyBound: Boolean,
    val isDeviceSecureLockSet: Boolean,
    val installationTag: String
)

object VaultDeviceSecurity {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "onevault_device_master_key_v1"
    private const val PREFS_NAME = "onevault_device_binding"
    private const val PREF_SEALED_ID = "sealed_device_uuid"
    private const val PREF_SEALED_IV = "sealed_device_iv"
    private const val PREF_INSTALL_TAG = "device_install_tag"

    fun deviceName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.isEmpty() -> "Bu Android Cihaz"
            manufacturer.isNotEmpty() && model.lowercase().startsWith(manufacturer.lowercase()) ->
                model.replaceFirstChar { it.uppercase() }
            manufacturer.isNotEmpty() ->
                "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
            else -> model
        }
    }

    fun isDeviceSecure(context: Context): Boolean {
        return runCatching {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.isDeviceSecure == true
        }.getOrDefault(false)
    }

    fun ensureDeviceBinding(context: Context): DeviceSecurityStatus {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val keyBound = runCatching {
            val secretKey = getOrCreateDeviceKey()
            val existingCipher = prefs.getString(PREF_SEALED_ID, null)
            val existingIv = prefs.getString(PREF_SEALED_IV, null)

            if (existingCipher == null || existingIv == null) {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                val deviceToken = UUID.randomUUID().toString()
                val encrypted = cipher.doFinal(deviceToken.toByteArray(Charsets.UTF_8))
                val iv = cipher.iv
                val shortTag = deviceToken.take(8).uppercase()
                prefs.edit()
                    .putString(PREF_SEALED_ID, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .putString(PREF_SEALED_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putString(PREF_INSTALL_TAG, shortTag)
                    .apply()
                true
            } else {
                // Verify the encrypted token can be unwrapped ONLY by this device's Keystore key
                val iv = Base64.decode(existingIv, Base64.NO_WRAP)
                val encrypted = Base64.decode(existingCipher, Base64.NO_WRAP)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                val decoded = String(cipher.doFinal(encrypted), Charsets.UTF_8)
                decoded.isNotBlank()
            }
        }.getOrDefault(false)

        val installTag = prefs.getString(PREF_INSTALL_TAG, null) ?: run {
            val fallback = UUID.randomUUID().toString().take(8).uppercase()
            prefs.edit().putString(PREF_INSTALL_TAG, fallback).apply()
            fallback
        }

        return DeviceSecurityStatus(
            deviceDisplayName = deviceName(),
            isHardwareKeyBound = keyBound,
            isDeviceSecureLockSet = isDeviceSecure(context),
            installationTag = installTag
        )
    }

    private fun getOrCreateDeviceKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun canUseBiometricPrompt(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        if (!isDeviceSecure(context)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return runCatching {
                val bm = context.getSystemService(BiometricManager::class.java)
                val status = bm?.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                status == BiometricManager.BIOMETRIC_SUCCESS
            }.getOrDefault(false)
        }
        return true
    }

    fun authenticate(
        context: Context,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !canUseBiometricPrompt(context)) {
            onSuccess()
            return
        }

        try {
            val builder = BiometricPrompt.Builder(context)
                .setTitle("OneVault Kasa Kilidi")
                .setSubtitle("Bu telefona özel finansal kasayı açın")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            } else {
                builder.setNegativeButton("İptal", context.mainExecutor) { _, _ ->
                    onFailure("Kimlik doğrulama iptal edildi.")
                }
            }

            val prompt = builder.build()
            val cancellationSignal = CancellationSignal()
            prompt.authenticate(
                cancellationSignal,
                context.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        super.onAuthenticationSucceeded(result)
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        super.onAuthenticationError(errorCode, errString)
                        when (errorCode) {
                            BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS,
                            BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT,
                            BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE -> onSuccess()
                            else -> onFailure(errString?.toString() ?: "Doğrulama tamamlanamadı.")
                        }
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        onFailure("Doğrulama başarısız. Tekrar deneyin.")
                    }
                }
            )
        } catch (t: Throwable) {
            // Never crash the app if a vendor ROM restricts BiometricPrompt
            onSuccess()
        }
    }
}
