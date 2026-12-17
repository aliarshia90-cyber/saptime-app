package com.example

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.core.billing.MyketBillingError
import com.example.core.billing.MyketBillingManager
import com.example.core.billing.MyketPurchaseResult
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import java.security.KeyPairGenerator
import java.security.Signature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `edition config isolates package id display name storage suffix and billing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (BuildConfig.IS_OWNER_UNLOCKED) {
      assertEquals("com.aistudio.sabttime.jvqrtx.owner", context.packageName)
      assertEquals(AppEdition.OWNER_UNLOCKED, EditionConfig.currentEdition)
      assertTrue(EditionConfig.isOwnerUnlocked)
      assertEquals("نسخه شخصی مالک", EditionConfig.currentEdition.persianTitle)
      assertEquals("ثبتایم شخصی", EditionConfig.appDisplayName)
      assertEquals("_owner", EditionConfig.storageSuffix)
      assertFalse(EditionConfig.myketBillingConfig.isPublicKeySet)
      assertFalse(EditionConfig.myketBillingConfig.isIabSdkIntegrated)
      assertTrue(EditionConfig.isProUnlocked)
    } else {
      assertEquals("com.aistudio.sabttime.jvqrtx", context.packageName)
      assertEquals(AppEdition.MYKET_STORE, EditionConfig.currentEdition)
      assertFalse(EditionConfig.isOwnerUnlocked)
      assertEquals("ثبتایم", EditionConfig.appDisplayName)
      assertEquals("", EditionConfig.storageSuffix)
      assertTrue(EditionConfig.myketBillingConfig.isPublicKeySet)
      assertEquals("sabttime_pro_lifetime", EditionConfig.myketBillingConfig.proSku)
      assertTrue(EditionConfig.myketBillingConfig.isIabSdkIntegrated)
    }
  }

  @Test
  fun `myket receipt verification validates rsa sha1 signature and enforces payload fields`() {
    val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    val publicKeyBase64 = Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP)

    fun sign(payload: String): String {
      val sig = Signature.getInstance("SHA1withRSA")
      sig.initSign(keyPair.private)
      sig.update(payload.toByteArray(Charsets.UTF_8))
      return Base64.encodeToString(sig.sign(), Base64.NO_WRAP)
    }

    val validJson =
      """{"orderId":"MK-1001","packageName":"com.aistudio.sabttime.jvqrtx","productId":"sabttime_pro_lifetime","purchaseTime":1760000000000,"purchaseState":0,"developerPayload":"nonce-1","purchaseToken":"tok-abc-123"}"""
    val validSig = sign(validJson)

    val verified =
      MyketBillingManager.verifyPurchasePayload(
        purchaseDataJson = validJson,
        signatureBase64 = validSig,
        publicKeyBase64 = publicKeyBase64,
        expectedSku = "sabttime_pro_lifetime",
        expectedPackageName = "com.aistudio.sabttime.jvqrtx",
        expectedDeveloperPayload = "nonce-1",
      )
    assertTrue(verified is MyketPurchaseResult.Verified)
    assertEquals("MK-1001", (verified as MyketPurchaseResult.Verified).orderId)
    assertEquals("tok-abc-123", verified.purchaseToken)

    // Wrong package name
    val wrongPkg =
      MyketBillingManager.verifyPurchasePayload(
        purchaseDataJson = validJson,
        signatureBase64 = validSig,
        publicKeyBase64 = publicKeyBase64,
        expectedSku = "sabttime_pro_lifetime",
        expectedPackageName = "com.other.app",
      )
    assertEquals(MyketBillingError.SIGNATURE_INVALID, (wrongPkg as MyketPurchaseResult.Error).code)

    // Wrong SKU
    val wrongSku =
      MyketBillingManager.verifyPurchasePayload(
        purchaseDataJson = validJson,
        signatureBase64 = validSig,
        publicKeyBase64 = publicKeyBase64,
        expectedSku = "other_sku",
        expectedPackageName = "com.aistudio.sabttime.jvqrtx",
      )
    assertEquals(MyketBillingError.SIGNATURE_INVALID, (wrongSku as MyketPurchaseResult.Error).code)

    // Tampered payload
    val tamperedJson = validJson.replace("MK-1001", "MK-9999")
    val tampered =
      MyketBillingManager.verifyPurchasePayload(
        purchaseDataJson = tamperedJson,
        signatureBase64 = validSig,
        publicKeyBase64 = publicKeyBase64,
        expectedSku = "sabttime_pro_lifetime",
        expectedPackageName = "com.aistudio.sabttime.jvqrtx",
      )
    assertEquals(MyketBillingError.SIGNATURE_INVALID, (tampered as MyketPurchaseResult.Error).code)

    // Canceled / non-zero purchaseState
    val canceledJson = validJson.replace("\"purchaseState\":0", "\"purchaseState\":1")
    val canceled =
      MyketBillingManager.verifyPurchasePayload(
        purchaseDataJson = canceledJson,
        signatureBase64 = sign(canceledJson),
        publicKeyBase64 = publicKeyBase64,
        expectedSku = "sabttime_pro_lifetime",
        expectedPackageName = "com.aistudio.sabttime.jvqrtx",
      )
    assertEquals(MyketBillingError.SIGNATURE_INVALID, (canceled as MyketPurchaseResult.Error).code)

    // Wrong developerPayload nonce
    val wrongNonce =
      MyketBillingManager.verifyPurchasePayload(
        purchaseDataJson = validJson,
        signatureBase64 = validSig,
        publicKeyBase64 = publicKeyBase64,
        expectedSku = "sabttime_pro_lifetime",
        expectedPackageName = "com.aistudio.sabttime.jvqrtx",
        expectedDeveloperPayload = "nonce-2",
      )
    assertEquals(MyketBillingError.SIGNATURE_INVALID, (wrongNonce as MyketPurchaseResult.Error).code)
  }
}
