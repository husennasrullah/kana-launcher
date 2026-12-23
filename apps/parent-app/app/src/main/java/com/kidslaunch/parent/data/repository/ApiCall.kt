package com.kidslaunch.parent.data.repository

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.kidslaunch.parent.data.remote.dto.ApiResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/** Error yang pesannya aman ditampilkan langsung ke pengguna. */
class UserFacingException(
    message: String,
    /** HTTP status bila berasal dari server; null untuk error jaringan/lainnya. */
    val statusCode: Int? = null,
) : Exception(message) {
    /** 403 dari server = fitur dibatasi tier (mis. batas 5 app, remote control, riwayat laporan). */
    val isTierLimit: Boolean get() = statusCode == 403
}

/** Jalankan panggilan API di IO dan ubah semua kegagalan menjadi [UserFacingException]. */
internal suspend fun <T> apiCall(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e.toUserFacing())
    }
}

/** Ambil `data` dari response; `success=false` atau data kosong dianggap error. */
internal fun <T> ApiResponse<T>.requireData(): T =
    data ?: throw UserFacingException(message ?: "Terjadi gangguan. Coba lagi sebentar.")

internal fun Throwable.toUserFacing(): UserFacingException = when (this) {
    is UserFacingException -> this
    is HttpException -> UserFacingException(
        serverMessage(this) ?: "Terjadi kesalahan (${code()})",
        statusCode = code(),
    )
    is IOException -> UserFacingException("Tidak bisa terhubung. Cek koneksi internet kamu.")
    else -> UserFacingException(message ?: "Terjadi kesalahan")
}

/** Error server berbentuk `{ success:false, message, statusCode, ... }`. */
private fun serverMessage(e: HttpException): String? = runCatching {
    val body = e.response()?.errorBody()?.string().orEmpty()
    (JsonParser.parseString(body) as? JsonObject)?.get("message")?.asString
}.getOrNull()
