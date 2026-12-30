package io.github.wilsonbia7.muhur.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

/**
 * Asks the phone to confirm the user with the fingerprint or screen lock already set up on it.
 * The system draws the prompt and only reports the outcome; no PIN or fingerprint reaches the app.
 */
class Authenticator(private val activity: Activity) {
    private var running: CancellationSignal? = null

    fun ask(title: String, onMiss: () -> Unit, onSuccess: () -> Unit) {
        if (running != null) return
        val signal = CancellationSignal()
        running = signal
        BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .setConfirmationRequired(false)
            .build()
            .authenticate(signal, activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (running !== signal) return
                    running = null
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    if (running === signal) onMiss()
                }

                override fun onAuthenticationError(code: Int, message: CharSequence) {
                    if (running === signal) running = null
                }
            })
    }

    fun cancel() {
        val signal = running
        running = null
        signal?.cancel()
    }

    companion object {
        fun hasScreenLock(context: Context): Boolean =
            context.getSystemService(KeyguardManager::class.java).isDeviceSecure
    }
}
