package com.example.core.billing

import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Parcel
import android.util.Base64
import com.example.core.edition.EditionConfig
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

sealed interface MyketPurchaseResult {
  data class LaunchCheckout(val intentSender: IntentSender) : MyketPurchaseResult
  data class Verified(val orderId: String, val purchaseToken: String) : MyketPurchaseResult
  data class Error(val reasonFa: String, val code: MyketBillingError) : MyketPurchaseResult
}

enum class MyketBillingError {
  PANEL_NOT_CONFIGURED,
  MYKET_NOT_INSTALLED,
  NO_INTERNET,
  SERVICE_UNAVAILABLE,
  BILLING_UNAVAILABLE,
  USER_CANCELED,
  ITEM_ALREADY_OWNED,
  SIGNATURE_INVALID,
  UNKNOWN,
}

data class MyketSkuInfo(
  val sku: String,
  val priceText: String,
  val title: String,
)

/**
 * Official Myket In-App Billing v3 client using Myket's bound service
 * (`ir.mservices.market.InAppBillingService.BIND` on package `ir.mservices.market`)
 * and RSA-SHA1 signature verification with [EditionConfig.myketBillingConfig].
 * Contains zero fake purchase approval or external non-Myket gateways.
 */
object MyketBillingManager {
  private const val MYKET_PACKAGE = "ir.mservices.market"
  private const val MYKET_BIND_ACTION = "ir.mservices.market.InAppBillingService.BIND"
  private const val IAB_DESCRIPTOR = "com.android.vending.billing.IInAppBillingService"

  private const val TX_IS_BILLING_SUPPORTED = IBinder.FIRST_CALL_TRANSACTION + 0
  private const val TX_GET_SKU_DETAILS = IBinder.FIRST_CALL_TRANSACTION + 1
  private const val TX_GET_BUY_INTENT = IBinder.FIRST_CALL_TRANSACTION + 2
  private const val TX_GET_PURCHASES = IBinder.FIRST_CALL_TRANSACTION + 3

  private const val RESPONSE_OK = 0
  private const val RESPONSE_USER_CANCELED = 1
  private const val RESPONSE_SERVICE_UNAVAILABLE = 2
  private const val RESPONSE_BILLING_UNAVAILABLE = 3
  private const val RESPONSE_ITEM_ALREADY_OWNED = 7

  fun isMyketInstalled(context: Context): Boolean {
    val serviceIntent = Intent(MYKET_BIND_ACTION).setPackage(MYKET_PACKAGE)
    val resolved =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.queryIntentServices(
          serviceIntent,
          PackageManager.ResolveInfoFlags.of(0),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.queryIntentServices(serviceIntent, 0)
      }
    return resolved.isNotEmpty()
  }

  fun isInternetConnected(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  suspend fun startPurchase(context: Context): MyketPurchaseResult =
    withContext(Dispatchers.IO) {
      val cfg = EditionConfig.myketBillingConfig
      if (!cfg.isPublicKeySet || !cfg.isSkuSet) {
        return@withContext MyketPurchaseResult.Error(
          reasonFa =
            "کلید عمومی یا شناسه محصول (SKU) هنوز در پنل مایکت ثبت و در gradle.properties وارد نشده است.",
          code = MyketBillingError.PANEL_NOT_CONFIGURED,
        )
      }
      if (!isInternetConnected(context)) {
        return@withContext MyketPurchaseResult.Error(
          reasonFa = "اتصال اینترنت برقرار نیست. لطفاً اینترنت دستگاه را بررسی کنید.",
          code = MyketBillingError.NO_INTERNET,
        )
      }
      if (!isMyketInstalled(context)) {
        return@withContext MyketPurchaseResult.Error(
          reasonFa = "فروشگاه مایکت روی دستگاه نصب نیست.",
          code = MyketBillingError.MYKET_NOT_INSTALLED,
        )
      }

      withMyketService(context) { binder ->
        val supportCode = callIsBillingSupported(binder, context.packageName)
        if (supportCode != RESPONSE_OK) {
          return@withMyketService mapResponseCodeError(supportCode)
        }
        val payload = "sabttime_${System.currentTimeMillis()}"
        val buyBundle = callGetBuyIntent(binder, context.packageName, cfg.proSku, payload)
        val responseCode = buyBundle?.getInt("RESPONSE_CODE", -1) ?: -1
        if (responseCode == RESPONSE_ITEM_ALREADY_OWNED) {
          return@withMyketService restorePurchasesInternal(binder, context.packageName, cfg.publicKey, cfg.proSku)
        }
        if (responseCode != RESPONSE_OK) {
          return@withMyketService mapResponseCodeError(responseCode)
        }
        val pendingIntent: PendingIntent? =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            buyBundle?.getParcelable("BUY_INTENT", PendingIntent::class.java)
          } else {
            @Suppress("DEPRECATION")
            buyBundle?.getParcelable("BUY_INTENT")
          }
        if (pendingIntent == null) {
          MyketPurchaseResult.Error(
            reasonFa = "دریافت پنجره پرداخت از مایکت ناموفق بود.",
            code = MyketBillingError.BILLING_UNAVAILABLE,
          )
        } else {
          MyketPurchaseResult.LaunchCheckout(pendingIntent.intentSender)
        }
      }
        ?: MyketPurchaseResult.Error(
          reasonFa = "امکان برقراری ارتباط با سرویس پرداخت مایکت وجود ندارد.",
          code = MyketBillingError.SERVICE_UNAVAILABLE,
        )
    }

  suspend fun restorePurchases(context: Context): MyketPurchaseResult =
    withContext(Dispatchers.IO) {
      val cfg = EditionConfig.myketBillingConfig
      if (!cfg.isPublicKeySet || !cfg.isSkuSet) {
        return@withContext MyketPurchaseResult.Error(
          reasonFa = "کلید عمومی یا SKU مایکت هنوز تنظیم نشده است.",
          code = MyketBillingError.PANEL_NOT_CONFIGURED,
        )
      }
      if (!isInternetConnected(context)) {
        return@withContext MyketPurchaseResult.Error(
          reasonFa = "برای بازیابی خرید از مایکت اتصال اینترنت لازم است.",
          code = MyketBillingError.NO_INTERNET,
        )
      }
      if (!isMyketInstalled(context)) {
        return@withContext MyketPurchaseResult.Error(
          reasonFa = "اپلیکیشن مایکت روی دستگاه نصب نیست.",
          code = MyketBillingError.MYKET_NOT_INSTALLED,
        )
      }

      withMyketService(context) { binder ->
        restorePurchasesInternal(binder, context.packageName, cfg.publicKey, cfg.proSku)
      }
        ?: MyketPurchaseResult.Error(
          reasonFa = "اتصال به سرویس مایکت برقرار نشد.",
          code = MyketBillingError.SERVICE_UNAVAILABLE,
        )
    }

  suspend fun fetchSkuDetails(context: Context): MyketSkuInfo? =
    withContext(Dispatchers.IO) {
      val cfg = EditionConfig.myketBillingConfig
      if (!cfg.isPublicKeySet || !cfg.isSkuSet || !isMyketInstalled(context)) return@withContext null
      withMyketService(context) { binder ->
        val queryBundle =
          Bundle().apply { putStringArrayList("ITEM_ID_LIST", arrayListOf(cfg.proSku)) }
        val res = callGetSkuDetails(binder, context.packageName, queryBundle) ?: return@withMyketService null
        if (res.getInt("RESPONSE_CODE", -1) != RESPONSE_OK) return@withMyketService null
        val list = res.getStringArrayList("DETAILS_LIST") ?: return@withMyketService null
        val firstJson = list.firstOrNull() ?: return@withMyketService null
        val obj = JSONObject(firstJson)
        MyketSkuInfo(
          sku = obj.optString("productId", cfg.proSku),
          priceText = obj.optString("price", ""),
          title = obj.optString("title", "نسخه حرفه‌ای ثبتایم"),
        )
      }
    }

  fun handleCheckoutResult(resultCode: Int, data: Intent?): MyketPurchaseResult {
    if (resultCode == Activity.RESULT_CANCELED) {
      return MyketPurchaseResult.Error(
        reasonFa = "خرید توسط کاربر لغو شد.",
        code = MyketBillingError.USER_CANCELED,
      )
    }
    if (resultCode != Activity.RESULT_OK || data == null) {
      return MyketPurchaseResult.Error(
        reasonFa = "پاسخ پرداخت از مایکت دریافت نشد.",
        code = MyketBillingError.UNKNOWN,
      )
    }
    val responseCode = data.getIntExtra("RESPONSE_CODE", -1)
    if (responseCode != RESPONSE_OK) {
      return mapResponseCodeError(responseCode)
    }
    val purchaseData = data.getStringExtra("INAPP_PURCHASE_DATA").orEmpty()
    val signature = data.getStringExtra("INAPP_DATA_SIGNATURE").orEmpty()
    val cfg = EditionConfig.myketBillingConfig
    return verifyPurchasePayload(purchaseData, signature, cfg.publicKey, cfg.proSku)
  }

  fun verifyPurchasePayload(
    purchaseDataJson: String,
    signatureBase64: String,
    publicKeyBase64: String,
    expectedSku: String,
  ): MyketPurchaseResult {
    if (publicKeyBase64.isBlank() || purchaseDataJson.isBlank() || signatureBase64.isBlank()) {
      return MyketPurchaseResult.Error(
        reasonFa = "اطلاعات امضا یا کلید عمومی مایکت ناقص است.",
        code = MyketBillingError.SIGNATURE_INVALID,
      )
    }
    val validSignature = verifyRsaSha1Signature(publicKeyBase64, purchaseDataJson, signatureBase64)
    if (!validSignature) {
      return MyketPurchaseResult.Error(
        reasonFa = "امضای دیجیتال تراکنش مایکت نامعتبر است.",
        code = MyketBillingError.SIGNATURE_INVALID,
      )
    }
    return runCatching {
      val json = JSONObject(purchaseDataJson)
      val sku = json.optString("productId")
      val state = json.optInt("purchaseState", 0)
      val orderId = json.optString("orderId", "")
      val token = json.optString("purchaseToken", "")
      if (sku != expectedSku || state != 0) {
        MyketPurchaseResult.Error(
          reasonFa = "شناسه محصول یا وضعیت خرید معتبر نیست.",
          code = MyketBillingError.SIGNATURE_INVALID,
        )
      } else {
        MyketPurchaseResult.Verified(orderId = orderId, purchaseToken = token)
      }
    }.getOrElse {
      MyketPurchaseResult.Error(
        reasonFa = "خطا در خواندن رسید خرید مایکت.",
        code = MyketBillingError.UNKNOWN,
      )
    }
  }

  fun verifyRsaSha1Signature(
    base64PublicKey: String,
    signedData: String,
    signatureBase64: String,
  ): Boolean {
    return runCatching {
      val decodedKey = Base64.decode(base64PublicKey, Base64.DEFAULT)
      val keyFactory = KeyFactory.getInstance("RSA")
      val publicKey = keyFactory.generatePublic(X509EncodedKeySpec(decodedKey))
      val sig = Signature.getInstance("SHA1withRSA")
      sig.initVerify(publicKey)
      sig.update(signedData.toByteArray(Charsets.UTF_8))
      sig.verify(Base64.decode(signatureBase64, Base64.DEFAULT))
    }.getOrDefault(false)
  }

  private fun restorePurchasesInternal(
    binder: IBinder,
    packageName: String,
    publicKey: String,
    expectedSku: String,
  ): MyketPurchaseResult {
    val bundle = callGetPurchases(binder, packageName) ?: return MyketPurchaseResult.Error(
      reasonFa = "دریافت سوابق خرید از مایکت ناموفق بود.",
      code = MyketBillingError.SERVICE_UNAVAILABLE,
    )
    val responseCode = bundle.getInt("RESPONSE_CODE", -1)
    if (responseCode != RESPONSE_OK) return mapResponseCodeError(responseCode)

    val itemList = bundle.getStringArrayList("INAPP_PURCHASE_ITEM_LIST") ?: emptyList()
    val dataList = bundle.getStringArrayList("INAPP_PURCHASE_DATA_LIST") ?: emptyList()
    val sigList = bundle.getStringArrayList("INAPP_DATA_SIGNATURE_LIST") ?: emptyList()

    for (i in itemList.indices) {
      if (itemList[i] == expectedSku && i < dataList.size && i < sigList.size) {
        val verified = verifyPurchasePayload(dataList[i], sigList[i], publicKey, expectedSku)
        if (verified is MyketPurchaseResult.Verified) return verified
      }
    }

    return MyketPurchaseResult.Error(
      reasonFa = "سابقه خرید فعالی برای نسخه حرفه‌ای در حساب مایکت یافت نشد.",
      code = MyketBillingError.UNKNOWN,
    )
  }

  private fun mapResponseCodeError(code: Int): MyketPurchaseResult.Error =
    when (code) {
      RESPONSE_USER_CANCELED ->
        MyketPurchaseResult.Error("خرید توسط کاربر لغو شد.", MyketBillingError.USER_CANCELED)
      RESPONSE_SERVICE_UNAVAILABLE ->
        MyketPurchaseResult.Error(
          "اتصال به سرور مایکت برقرار نیست؛ لطفاً اینترنت را بررسی کنید.",
          MyketBillingError.NO_INTERNET,
        )
      RESPONSE_BILLING_UNAVAILABLE ->
        MyketPurchaseResult.Error(
          "سرویس پرداخت مایکت در دسترس نیست (وارد حساب مایکت شوید).",
          MyketBillingError.BILLING_UNAVAILABLE,
        )
      else ->
        MyketPurchaseResult.Error(
          "خطای پرداخت مایکت (کد $code).",
          MyketBillingError.UNKNOWN,
        )
    }

  private suspend fun <T> withMyketService(
    context: Context,
    block: (IBinder) -> T,
  ): T? =
    withTimeoutOrNull(8000L) {
      suspendCancellableCoroutine { cont ->
        val intent = Intent(MYKET_BIND_ACTION).setPackage(MYKET_PACKAGE)
        val conn =
          object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
              val result = service?.let { runCatching { block(it) }.getOrNull() }
              runCatching { context.unbindService(this) }
              if (cont.isActive) cont.resume(result)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
              if (cont.isActive) cont.resume(null)
            }
          }
        val bound = runCatching { context.bindService(intent, conn, Context.BIND_AUTO_CREATE) }.getOrDefault(false)
        if (!bound && cont.isActive) {
          cont.resume(null)
        }
        cont.invokeOnCancellation { runCatching { context.unbindService(conn) } }
      }
    }

  private fun callIsBillingSupported(binder: IBinder, pkg: String): Int {
    val data = Parcel.obtain()
    val reply = Parcel.obtain()
    return try {
      data.writeInterfaceToken(IAB_DESCRIPTOR)
      data.writeInt(3)
      data.writeString(pkg)
      data.writeString("inapp")
      binder.transact(TX_IS_BILLING_SUPPORTED, data, reply, 0)
      reply.readException()
      reply.readInt()
    } finally {
      reply.recycle()
      data.recycle()
    }
  }

  private fun callGetSkuDetails(binder: IBinder, pkg: String, skusBundle: Bundle): Bundle? {
    val data = Parcel.obtain()
    val reply = Parcel.obtain()
    return try {
      data.writeInterfaceToken(IAB_DESCRIPTOR)
      data.writeInt(3)
      data.writeString(pkg)
      data.writeString("inapp")
      data.writeInt(1)
      skusBundle.writeToParcel(data, 0)
      binder.transact(TX_GET_SKU_DETAILS, data, reply, 0)
      reply.readException()
      if (reply.readInt() != 0) Bundle.CREATOR.createFromParcel(reply) else null
    } finally {
      reply.recycle()
      data.recycle()
    }
  }

  private fun callGetBuyIntent(
    binder: IBinder,
    pkg: String,
    sku: String,
    payload: String,
  ): Bundle? {
    val data = Parcel.obtain()
    val reply = Parcel.obtain()
    return try {
      data.writeInterfaceToken(IAB_DESCRIPTOR)
      data.writeInt(3)
      data.writeString(pkg)
      data.writeString(sku)
      data.writeString("inapp")
      data.writeString(payload)
      binder.transact(TX_GET_BUY_INTENT, data, reply, 0)
      reply.readException()
      if (reply.readInt() != 0) Bundle.CREATOR.createFromParcel(reply) else null
    } finally {
      reply.recycle()
      data.recycle()
    }
  }

  private fun callGetPurchases(binder: IBinder, pkg: String): Bundle? {
    val data = Parcel.obtain()
    val reply = Parcel.obtain()
    return try {
      data.writeInterfaceToken(IAB_DESCRIPTOR)
      data.writeInt(3)
      data.writeString(pkg)
      data.writeString("inapp")
      data.writeString(null)
      binder.transact(TX_GET_PURCHASES, data, reply, 0)
      reply.readException()
      if (reply.readInt() != 0) Bundle.CREATOR.createFromParcel(reply) else null
    } finally {
      reply.recycle()
      data.recycle()
    }
  }
}
