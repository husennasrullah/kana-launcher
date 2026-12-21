package com.kidslaunch.parent.ui.subscription

import com.kidslaunch.shared.brand.BrandButton as Button
import com.kidslaunch.parent.ui.common.ParentTopBar
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.domain.PLAN_FEATURES
import com.kidslaunch.parent.domain.PlanAction
import com.kidslaunch.parent.domain.PlanFeature
import com.kidslaunch.parent.domain.parseInstant
import com.kidslaunch.parent.domain.planAction
import com.kidslaunch.parent.domain.tierLabel
import com.kidslaunch.parent.domain.formatRupiah
import com.kidslaunch.parent.ui.common.ErrorState
import com.kidslaunch.parent.ui.common.FullScreenLoading
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.SubscriptionTier
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("in", "ID"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    onBack: () -> Unit,
    onUpgrade: (SubscriptionTier) -> Unit,
    onOpenPayment: (String) -> Unit,
    onCancelPayment: () -> Unit,
    onRetry: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message, state.error) {
        (state.message ?: state.error)?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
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
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FamilyBanner("Pilihan untuk setiap keluarga", "Mulai dari kebutuhan sederhana, tingkatkan saat keluargamu membutuhkan lebih.")
                status.expiresAt?.let { exp ->
                    val date = parseInstant(exp)?.let { DATE_FMT.format(ZonedDateTime.ofInstant(it, com.kidslaunch.parent.domain.WIB)) } ?: exp
                    Text("Paket ${tierLabel(status.tier)} aktif sampai $date", color = ParentColors.TextMuted)
                }
                if (state.verifying) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Mengecek konfirmasi pembayaran…")
                    }
                }
                listOf(SubscriptionTier.FREE, SubscriptionTier.PREMIUM, SubscriptionTier.FAMILY).forEachIndexed { index, plan ->
                    PlanCard(
                        plan = plan,
                        current = status.tier,
                        busy = state.creating != null || state.verifying,
                        creating = state.creating == plan,
                        features = PLAN_FEATURES,
                        column = index,
                        onUpgrade = { onUpgrade(plan) },
                    )
                }
                Text(
                    "Pembayaran diproses Midtrans. Paket aktif otomatis setelah pembayaran dikonfirmasi. Memperpanjang paket yang sama menambah 30 hari.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParentColors.TextMuted,
                )
            }
        }
    }
    state.paymentUrl?.let { url ->
        AlertDialog(
            onDismissRequest = onCancelPayment,
            title = { Text("Lanjutkan pembayaran?") },
            text = { Text("Jumlah transaksi: ${formatRupiah(state.paymentAmount ?: 0)}. Periksa kembali jumlah pada halaman Midtrans sebelum membayar.") },
            confirmButton = { TextButton(onClick = { onOpenPayment(url) }) { Text("Buka pembayaran") } },
            dismissButton = { TextButton(onClick = onCancelPayment) { Text("Batal") } },
        )
    }
}

@Composable
private fun PlanCard(
    plan: SubscriptionTier,
    current: SubscriptionTier,
    busy: Boolean,
    creating: Boolean,
    features: List<PlanFeature>,
    column: Int,
    onUpgrade: () -> Unit,
) {
    val isCurrent = plan == current
    val action = planAction(current, plan)
    Card(
        Modifier.fillMaxWidth().then(
            if (isCurrent) Modifier.border(2.dp, ParentColors.Primary, RoundedCornerShape(18.dp)) else Modifier,
        ),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(tierLabel(plan), style = MaterialTheme.typography.titleLarge)
                if (isCurrent) Text("Paket kamu", color = ParentColors.Primary, fontWeight = FontWeight.Bold)
            }
            Text(when (plan) {
                SubscriptionTier.FREE -> "Rp0"
                SubscriptionTier.PREMIUM -> "Rp29.000 / 30 hari"
                SubscriptionTier.FAMILY -> "Rp49.000 / 30 hari"
            }, style = MaterialTheme.typography.headlineSmall, color = ParentColors.Primary)
            features.filterNot { it.label.startsWith("Harga") }.forEach { f ->
                val value = when (column) {
                    0 -> f.free
                    1 -> f.premium
                    else -> f.family
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(f.label, Modifier.weight(1f), color = ParentColors.TextMuted, style = MaterialTheme.typography.bodySmall)
                    Text(value, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (action != PlanAction.None) {
                Box(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Button(onClick = onUpgrade, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        if (creating) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text(if (action == PlanAction.Renew) "Perpanjang 30 hari" else "Upgrade ke ${tierLabel(plan)}")
                    }
                }
            }
        }
    }
}
