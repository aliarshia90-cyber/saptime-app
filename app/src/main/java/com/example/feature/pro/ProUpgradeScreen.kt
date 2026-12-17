package com.example.feature.pro

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.FilePresent
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.billing.MyketBillingManager
import com.example.core.billing.MyketPurchaseResult
import com.example.core.billing.MyketSkuInfo
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.edition.AppEdition
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard
import kotlinx.coroutines.launch

@Composable
fun ProUpgradeScreen(
  uiState: SabttimeUiState,
  onMyketPurchaseVerified: (MyketPurchaseResult.Verified) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val theme = LocalSabttimeTheme.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isLoadingBilling by remember { mutableStateOf(false) }
  var billingStatusMessage by remember { mutableStateOf<String?>(null) }
  var skuInfo by remember { mutableStateOf<MyketSkuInfo?>(null) }

  LaunchedEffect(uiState.edition, uiState.myketBillingConfig.publicKey) {
    if (uiState.edition == AppEdition.MYKET_STORE && uiState.myketBillingConfig.isPublicKeySet) {
      skuInfo = MyketBillingManager.fetchSkuDetails(context)
    }
  }

  val checkoutLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
      val verifiedResult =
        MyketBillingManager.handleCheckoutResult(
          resultCode = res.resultCode,
          data = res.data,
          expectedPackageName = context.packageName,
        )
      isLoadingBilling = false
      when (verifiedResult) {
        is MyketPurchaseResult.Verified -> {
          billingStatusMessage = "خرید مایکت تایید شد (سفارش: ${verifiedResult.orderId.ifBlank { "ثبت‌شده" }})"
          onMyketPurchaseVerified(verifiedResult)
          onShowMessage("نسخه حرفه‌ای (PRO) با موفقیت فعال شد!")
        }
        is MyketPurchaseResult.Error -> {
          billingStatusMessage = verifiedResult.reasonFa
          onShowMessage(verifiedResult.reasonFa)
        }
        is MyketPurchaseResult.LaunchCheckout -> Unit
      }
    }

  SabttimeThemedBackdrop(theme = theme, modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        OutlinedButton(
          onClick = onBack,
          modifier = Modifier.height(48.dp).testTag("pro_upgrade_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
          Spacer(modifier = Modifier.padding(horizontal = 4.dp))
          Text("بازگشت")
        }
      }

      item {
        SabttimeThemedCard(theme = theme, headerBandTitle = "ثبتایم حرفه‌ای (PRO)") {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (uiState.isProUnlocked) Icons.Rounded.Verified else Icons.Rounded.Storefront,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
            Column {
              Text(
                text =
                  if (uiState.isProUnlocked) "نسخه حرفه‌ای (PRO) فعال است"
                  else "ارتقا به نسخه حرفه‌ای از طریق مایکت",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (uiState.edition == AppEdition.OWNER_UNLOCKED)
                    "بیلد اختصاصی سازنده (ownerUnlocked) — تمامی قابلیت‌ها به‌صورت دائمی باز هستند."
                  else if (uiState.isProUnlocked)
                    "پرداخت درون‌برنامه‌ای مایکت روی این دستگاه تایید و فعال شده است."
                  else
                    "پرداخت امن و رسمی فقط از طریق درگاه پرداخت درون‌برنامه‌ای مایکت.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // PRO Features Showcase
      item {
        SabttimeThemedCard(theme = theme, headerBandTitle = "امکانات نسخه PRO") {
          Text("امکانات حرفه‌ای ثبتایم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          ProBenefitRow(Icons.Rounded.Palette, "۶ تم حرفه‌ای با تغییر کامل چیدمان و ساختار کارت‌ها")
          ProBenefitRow(Icons.Rounded.FontDownload, "۵ فونت تایپوگرافی فارسی ویژه و خوانا")
          ProBenefitRow(Icons.Rounded.BarChart, "۳ نمودار سه‌بعدی پیشرفته (مقایسه چندماهه، روبان حجمی، ستون انباشته)")
          ProBenefitRow(Icons.Rounded.CompareArrows, "مقایسه هوشمند چندماهه و ابزارهای تحلیل انضباط کاری")
          ProBenefitRow(Icons.Rounded.Calculate, "شبیه‌ساز سناریوی حقوق، اضافه‌کاری و ضرایب")
          ProBenefitRow(Icons.Rounded.FilePresent, "خروجی فیش حقوقی تصویر (PNG)، PDF و اکسل (XLSX)")
          ProBenefitRow(Icons.Rounded.Backup, "پشتیبان‌گیری منظم چندنسخه‌ای JSON و بازیابی کامل")
          ProBenefitRow(Icons.Rounded.MusicNote, "انتخاب فایل صوتی از حافظه برای موزیک، صدای کلیک، اذان‌گو و بیدارباش")
        }
      }

      // Official Myket Purchase Card
      if (uiState.edition == AppEdition.MYKET_STORE) {
        item {
          val cfg = uiState.myketBillingConfig
          SabttimeThemedCard(theme = theme, headerBandTitle = "پرداخت رسمی مایکت") {
            Text(
              text = "وضعیت اتصال مایکت",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            StatusLine("نصب بودن مایکت", if (MyketBillingManager.isMyketInstalled(context)) "نصب شده" else "نصب نیست")
            StatusLine("شناسه محصول (SKU)", cfg.proSku)
            StatusLine(
              "کلید عمومی RSA مایکت",
              if (cfg.isPublicKeySet) "تنظیم‌شده" else "ناقص — هنوز در پنل مایکت ثبت و در gradle.properties وارد نشده است",
            )
            skuInfo?.let { info ->
              if (info.priceText.isNotBlank()) {
                StatusLine("مبلغ رسمی در مایکت", info.priceText)
              }
            }
            if (uiState.isMyketProVerified && uiState.myketOrderId.isNotBlank()) {
              StatusLine("کد سفارش تاییدشده", uiState.myketOrderId)
            }

            if (!cfg.isPublicKeySet) {
              Surface(
                shape = RoundedCornerShape((theme.cornerRadiusDp * 0.6f).dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary),
              ) {
                Text(
                  text =
                    "توجه: اتصال پرداخت درون‌برنامه‌ای مایکت آماده است، اما کلید عمومی RSA (`sabttime.myket.publicKey`) هنوز خالی است. تا زمان ثبت اپلیکیشن در پنل توسعه‌دهندگان مایکت و وارد کردن کلید در `gradle.properties`، امکان تایید خرید واقعی وجود ندارد و هیچ خرید ساختگی انجام نمی‌شود.",
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }

            billingStatusMessage?.let { msg ->
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            if (!uiState.isProUnlocked) {
              Button(
                onClick = {
                  isLoadingBilling = true
                  billingStatusMessage = null
                  scope.launch {
                    when (val res = MyketBillingManager.startPurchase(context)) {
                      is MyketPurchaseResult.LaunchCheckout -> {
                        val launchRes =
                          runCatching {
                            val req = IntentSenderRequest.Builder(res.intentSender).build()
                            checkoutLauncher.launch(req)
                          }
                        if (launchRes.isFailure) {
                          isLoadingBilling = false
                          val msg = "باز کردن پنجره پرداخت مایکت ناموفق بود."
                          billingStatusMessage = msg
                          onShowMessage(msg)
                        }
                      }
                      is MyketPurchaseResult.Verified -> {
                        isLoadingBilling = false
                        billingStatusMessage = "خرید تایید و فعال شد."
                        onMyketPurchaseVerified(res)
                        onShowMessage("نسخه PRO فعال شد!")
                      }
                      is MyketPurchaseResult.Error -> {
                        isLoadingBilling = false
                        billingStatusMessage = res.reasonFa
                        onShowMessage(res.reasonFa)
                      }
                    }
                  }
                },
                enabled = !isLoadingBilling,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("myket_buy_pro_button"),
              ) {
                if (isLoadingBilling) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                  Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                  Text("خرید نسخه PRO از مایکت")
                }
              }
            }

            OutlinedButton(
              onClick = {
                isLoadingBilling = true
                billingStatusMessage = null
                scope.launch {
                  val res = MyketBillingManager.restorePurchases(context)
                  isLoadingBilling = false
                  when (res) {
                    is MyketPurchaseResult.Verified -> {
                      billingStatusMessage = "خرید قبلی از مایکت بازیابی و تایید شد."
                      onMyketPurchaseVerified(res)
                      onShowMessage("خرید قبلی با موفقیت بازیابی شد!")
                    }
                    is MyketPurchaseResult.Error -> {
                      billingStatusMessage = res.reasonFa
                      onShowMessage(res.reasonFa)
                    }
                    is MyketPurchaseResult.LaunchCheckout -> Unit
                  }
                }
              },
              enabled = !isLoadingBilling,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("myket_restore_purchase_button"),
            ) {
              Icon(Icons.Rounded.Restore, contentDescription = null)
              Spacer(modifier = Modifier.padding(horizontal = 4.dp))
              Text("بازیابی خرید قبلی مایکت (پس از نصب مجدد)")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProBenefitRow(icon: ImageVector, text: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
  }
}

@Composable
private fun StatusLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  }
}
