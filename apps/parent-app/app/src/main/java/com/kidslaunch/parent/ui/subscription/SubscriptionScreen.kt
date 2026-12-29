package com.kidslaunch.parent.ui.subscription

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.domain.PLAN_FEATURES
import com.kidslaunch.parent.domain.formatRupiah
import com.kidslaunch.parent.domain.PlanAction
import com.kidslaunch.parent.domain.parseInstant
import com.kidslaunch.parent.domain.planAction
import com.kidslaunch.parent.domain.tierLabel
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.SubscriptionTier
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    onBack: () -> Unit,
    onUpgrade: (SubscriptionTier) -> Unit,
    onPaymentClosed: () -> Unit,
    onRetry: () -> Unit,
    onRedeem: (String) -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message, state.error) {
        (state.message ?: state.error)?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }

    ParentScaffold(
        topBar = {
            ParentTopBar("Paket langganan", onBack)
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val status = state.status
        when {
            state.loading -> FullScreenLoading(Modifier.padding(padding))
            status == null -> ErrorState(state.error ?: "Gagal memuat paket", onRetry, Modifier.padding(padding))
            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HeroCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        Crown(Modifier.size(26.dp).padding(top = 2.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pilihan untuk setiap keluarga", style = MaterialTheme.typography.titleMedium)
                            Text("Mulai dari kebutuhan sederhana, tingkatkan saat keluargamu membutuhkan lebih.",
                                style = MaterialTheme.typography.bodySmall, color = ParentColors.OnNightMuted)
                        }
                    }
                }
                status.expiresAt?.let { exp ->
                    val date = parseInstant(exp)?.let { DATE_FMT.format(ZonedDateTime.ofInstant(it, com.kidslaunch.parent.domain.WIB)) } ?: exp
                    Pill("Paket ${tierLabel(status.tier)} aktif sampai $date", container = ParentColors.Mint, content = ParentColors.Green)
                }
                if (state.verifying) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Mengecek konfirmasi pembayaran…")
                    }
                }
                listOf(SubscriptionTier.FREE, SubscriptionTier.PREMIUM, SubscriptionTier.FAMILY).forEach { plan ->
                    PlanCard(
                        plan = plan,
                        current = status.tier,
                        price = status.priceFor(plan),
                        busy = state.creating != null || state.verifying,
                        creating = state.creating == plan,
                        onUpgrade = { onUpgrade(plan) },
                    )
                }
                if (status.tier == SubscriptionTier.FREE) PromoCard(state.redeeming, onRedeem)
                Text(
                    "Pembayaran memakai QRIS lewat SumoPod. Paket aktif otomatis setelah pembayaran dikonfirmasi. Memperpanjang paket yang sama menambah 30 hari.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParentColors.TextMuted,
                )
            }
        }
    }
    state.paymentUrl?.let { url -> PaymentDialog(url, state.paymentAmount ?: 0, onPaymentClosed) }
}

@Composable
private fun PromoCard(redeeming: Boolean, onRedeem: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    ParentCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Punya kode coba gratis?", style = MaterialTheme.typography.titleMedium)
            Text("Masukkan kodenya untuk mencoba Premium 7 hari. Satu akun hanya bisa memakai satu kali.",
                style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
            OutlinedTextField(
                code, { code = it }, label = { Text("Kode coba gratis") }, singleLine = true,
                enabled = !redeeming, modifier = Modifier.fillMaxWidth(),
            )
            ParentButton(onClick = { onRedeem(code) }, enabled = !redeeming && code.isNotBlank(),
                modifier = Modifier.fillMaxWidth(), tone = ButtonTone.Dark) {
                if (redeeming) ButtonSpinner() else Text("Pakai kode")
            }
        }
    }
}

@Composable
private fun PlanCard(
    plan: SubscriptionTier,
    current: SubscriptionTier,
    price: Long?,
    busy: Boolean,
    creating: Boolean,
    onUpgrade: () -> Unit,
) {
    val featured = plan == SubscriptionTier.PREMIUM
    if (featured) {
        HeroCard {
            PlanContent(plan, current, price, busy, creating, onUpgrade)
        }
    } else {
        ParentCard {
            PlanContent(plan, current, price, busy, creating, onUpgrade)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanContent(
    plan: SubscriptionTier,
    current: SubscriptionTier,
    price: Long?,
    busy: Boolean,
    creating: Boolean,
    onUpgrade: () -> Unit,
) {
    val featured = plan == SubscriptionTier.PREMIUM
    val strong = if (featured) ParentColors.Cream else ParentColors.Ink
    val muted = if (featured) ParentColors.OnNightMuted else ParentColors.TextMuted
    val action = planAction(current, plan)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (featured) Crown(Modifier.size(22.dp))
            Text(tierLabel(plan), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = strong)
            if (plan == current) Pill("Paket kamu", container = ParentColors.Accent, content = ParentColors.Ink)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(price?.let(::formatRupiah) ?: "Harga belum tersedia", style = MaterialTheme.typography.headlineMedium, color = if (featured) ParentColors.Accent else ParentColors.Ink)
            if (price != null && plan != SubscriptionTier.FREE) Text("/ 30 hari", style = MaterialTheme.typography.bodySmall, color = muted,
                modifier = Modifier.align(Alignment.Bottom).padding(bottom = 4.dp))
        }
        HorizontalDivider(color = if (featured) ParentColors.NightRaised else ParentColors.Border)
        PLAN_FEATURES.forEach { feature ->
            val value = when (plan) {
                SubscriptionTier.FREE -> feature.free
                SubscriptionTier.PREMIUM -> feature.premium
                SubscriptionTier.FAMILY -> feature.family
            }
            val included = value != "Tidak"
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (included) Icons.Default.Check else Icons.Default.Close, null, Modifier.size(16.dp),
                    tint = if (!included) muted else if (featured) Color(0xFFFFD373) else ParentColors.Green,
                )
                Text(feature.label, Modifier.weight(1f), color = muted, style = MaterialTheme.typography.bodySmall)
                Text(value, style = MaterialTheme.typography.titleSmall, color = strong, textAlign = TextAlign.End)
            }
        }
        if (action != PlanAction.None) {
            ParentButton(onClick = onUpgrade, enabled = !busy && price != null, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                tone = if (featured) ButtonTone.Primary else ButtonTone.Dark) {
                if (creating) ButtonSpinner()
                else Text(if (action == PlanAction.Renew) "Perpanjang 30 hari" else "Upgrade ke ${tierLabel(plan)}")
            }
        }
    }
}

@Composable
private fun Crown(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
            moveTo(w * .08f, h * .31f)
            lineTo(w * .32f, h * .47f)
            lineTo(w * .5f, h * .15f)
            lineTo(w * .68f, h * .47f)
            lineTo(w * .92f, h * .31f)
            lineTo(w * .81f, h * .76f)
            lineTo(w * .19f, h * .76f)
            close()
        }
        drawPath(crown, ParentColors.Accent)
        drawLine(ParentColors.AccentLight, androidx.compose.ui.geometry.Offset(w * .2f, h * .85f),
            androidx.compose.ui.geometry.Offset(w * .8f, h * .85f), strokeWidth = h * .07f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}
