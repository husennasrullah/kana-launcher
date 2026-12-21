package com.kidslaunch.parent.domain

/** Validasi form auth di sisi klien. Aturan mengikuti DTO backend (`RegisterDto`, `LoginDto`). */
object AuthValidation {
    const val MIN_PASSWORD = 8
    const val MAX_PASSWORD = 72 // batas input bcrypt di server
    const val MAX_NAME = 100

    // Cukup longgar; server tetap memvalidasi dengan @IsEmail
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")

    fun emailError(email: String): String? = when {
        email.isBlank() -> "Email wajib diisi"
        !EMAIL.matches(email.trim()) -> "Format email tidak valid"
        else -> null
    }

    fun nameError(name: String): String? = when {
        name.isBlank() -> "Nama wajib diisi"
        name.trim().length > MAX_NAME -> "Nama maksimal $MAX_NAME karakter"
        else -> null
    }

    /** Untuk login cukup tidak kosong (aturan panjang hanya berlaku saat membuat password). */
    fun loginPasswordError(password: String): String? =
        if (password.isEmpty()) "Password wajib diisi" else null

    fun newPasswordError(password: String): String? = when {
        password.isEmpty() -> "Password wajib diisi"
        password.length < MIN_PASSWORD -> "Password minimal $MIN_PASSWORD karakter"
        password.length > MAX_PASSWORD -> "Password maksimal $MAX_PASSWORD karakter"
        else -> null
    }

    fun confirmPasswordError(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Konfirmasi password wajib diisi"
        password != confirm -> "Konfirmasi password tidak sama"
        else -> null
    }
}
