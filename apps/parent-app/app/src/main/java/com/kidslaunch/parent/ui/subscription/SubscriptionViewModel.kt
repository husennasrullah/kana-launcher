package com.kidslaunch.parent.ui.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.remote.dto.SubscriptionStatusDto
import com.kidslaunch.parent.data.repository.PaymentRepository
import com.kidslaunch.parent.data.repository.UserFacingException
import com.kidslaunch.parent.data.repository.SubscriptionRepository
import com.kidslaunch.parent.domain.paymentActivated
import com.kidslaunch.parent.domain.isSafePaymentUrl
import com.kidslaunch.shared.SubscriptionTier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionUiState(
    val loading: Boolean = true,
    val status: SubscriptionStatusDto? = null,
    /** Plan yang sedang dibuatkan transaksinya. */
    val creating: SubscriptionTier? = null,
    /** URL halaman bayar yang tampil di popup; null = popup tertutup. */
    val paymentUrl: String? = null,
    val paymentAmount: Long? = null,
    /** True selama app menunggu webhook pembayaran mengaktifkan paket. */
    val verifying: Boolean = false,
    val redeeming: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val subscriptions: SubscriptionRepository,
    private val payments: PaymentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SubscriptionUiState())
    val state: StateFlow<SubscriptionUiState> = _state.asStateFlow()

    private var before: SubscriptionStatusDto? = null

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            subscriptions.getStatus().fold(
                onSuccess = { s -> _state.update { it.copy(loading = false, status = s) } },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } },
            )
        }
    }

    fun upgrade(plan: SubscriptionTier) {
        if (_state.value.creating != null || plan == SubscriptionTier.FREE) return
        val price = _state.value.status?.priceFor(plan) ?: return
        before = _state.value.status
        _state.update { it.copy(creating = plan, error = null, message = null) }
        viewModelScope.launch {
            payments.create(plan.name, price).fold(
                onSuccess = { r ->
                    _state.update {
                        if (r.amount == price && isSafePaymentUrl(r.redirectUrl))
                            it.copy(creating = null, paymentUrl = r.redirectUrl, paymentAmount = r.amount)
                        else it.copy(creating = null, error = "Respons pembayaran tidak valid. Coba lagi.")
                    }
                },
                onFailure = { e ->
                    if ((e as? UserFacingException)?.statusCode == 409) {
                        val updated = subscriptions.getStatus().getOrNull()
                        _state.update { it.copy(creating = null, status = updated, error = e.message) }
                    } else {
                        _state.update { it.copy(creating = null, error = e.message) }
                    }
                },
            )
        }
    }

    /**
     * Dipanggil saat popup bayar ditutup, oleh pengguna atau alamat kembali. Aktivasi terjadi lewat webhook SumoPod (bisa tertunda beberapa detik), jadi status dipoll sebentar. Bila belum berubah, pengguna diberi tahu
     * jujur bahwa pembayaran belum terkonfirmasi, bukan dianggap gagal.
     */
    fun paymentClosed() {
        if (_state.value.paymentUrl == null) return // sudah ditutup
        val prior = before ?: _state.value.status
        _state.update { it.copy(paymentUrl = null, paymentAmount = null, verifying = true, message = null, error = null) }
        viewModelScope.launch {
            repeat(POLL_TIMES) { attempt ->
                val now = subscriptions.getStatus().getOrNull()
                if (now != null) {
                    _state.update { it.copy(status = now) }
                    if (prior != null && paymentActivated(prior.tier, prior.expiresAt, now.tier, now.expiresAt)) {
                        _state.update { it.copy(verifying = false, message = "Pembayaran berhasil. Paket aktif.") }
                        return@launch
                    }
                }
                if (attempt < POLL_TIMES - 1) delay(POLL_INTERVAL_MS)
            }
            _state.update {
                it.copy(
                    verifying = false,
                    message = "Pembayaran belum terkonfirmasi. Jika sudah membayar, paket aktif otomatis setelah dikonfirmasi; tarik ulang halaman ini nanti.",
                )
            }
        }
    }

    fun redeem(code: String) {
        if (_state.value.redeeming || code.isBlank()) return
        _state.update { it.copy(redeeming = true, error = null, message = null) }
        viewModelScope.launch {
            subscriptions.redeem(code).fold(
                onSuccess = {
                    val updated = subscriptions.getStatus().getOrNull()
                    _state.update {
                        it.copy(redeeming = false, status = updated ?: it.status, message = "Premium 7 hari aktif. Selamat mencoba!")
                    }
                },
                onFailure = { e -> _state.update { it.copy(redeeming = false, error = e.message) } },
            )
        }
    }

    fun messageShown() = _state.update { it.copy(message = null, error = null) }

    private companion object {
        const val POLL_TIMES = 8
        const val POLL_INTERVAL_MS = 3_000L
    }
}
