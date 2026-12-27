package com.example.core.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricHelper {
  private const val AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or
      BiometricManager.Authenticators.BIOMETRIC_WEAK

  fun isAvailable(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    return manager.canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
  }

  fun statusMessageFa(context: Context): String {
    val manager = BiometricManager.from(context)
    return when (manager.canAuthenticate(AUTHENTICATORS)) {
      BiometricManager.BIOMETRIC_SUCCESS -> "سخت‌افزار اثر انگشت / چهره آماده است"
      BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
        "هیچ اثر انگشت یا چهره‌ای در تنظیمات گوشی ثبت نشده است"
      BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
        "این دستگاه از احراز هویت بیومتریک پشتیبانی نمی‌کند"
      else -> "احراز هویت بیومتریک در حال حاضر در دسترس نیست"
    }
  }

  fun promptAuthenticate(
    activity: FragmentActivity,
    title: String = "ورود امن به ثبتایم",
    subtitle: String = "برای باز کردن برنامه از اثر انگشت یا تشخیص چهره استفاده کنید",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback =
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          super.onAuthenticationSucceeded(result)
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          super.onAuthenticationError(errorCode, errString)
          if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
          ) {
            onError(errString.toString())
          }
        }

        override fun onAuthenticationFailed() {
          super.onAuthenticationFailed()
          onError("تأیید بیومتریک ناموفق بود؛ دوباره تلاش کنید.")
        }
      }

    val promptInfo =
      BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText("استفاده از الگو")
        .setAllowedAuthenticators(AUTHENTICATORS)
        .build()

    BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
  }
}
