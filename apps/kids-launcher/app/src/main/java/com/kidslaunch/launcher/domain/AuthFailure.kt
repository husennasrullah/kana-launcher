package com.kidslaunch.launcher.domain

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Tindakan saat server menolak request. */
enum class AuthFailure {
    NONE,

    /** Orang tua menghapus device ini: lepaskan HP dan kembali ke pairing. */
    DEVICE_REMOVED,

    /** 401 lain (secret server berganti, database dipulihkan, token rusak): perlindungan TETAP berlaku. */
    TOKEN_REJECTED,
}

/** `code` pada body 401 dari `DeviceJwtStrategy` di backend. */
private const val CODE_DEVICE_REMOVED = "DEVICE_REMOVED"

fun classifyAuthFailure(httpStatus: Int, errorBody: String?): AuthFailure {
    if (httpStatus != 401) return AuthFailure.NONE
    val code = runCatching {
        (JsonParser.parseString(errorBody.orEmpty()) as? JsonObject)?.get("code")?.asString
    }.getOrNull()
    return if (code == CODE_DEVICE_REMOVED) AuthFailure.DEVICE_REMOVED else AuthFailure.TOKEN_REJECTED
}
