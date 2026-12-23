package com.kidslaunch.shared

import android.content.pm.ApplicationInfo

/**
 * Kategori tampilan di layar utama anak. Urutan enum = urutan tampil.
 * Server juga mengenal `AUTO` (belum dipilih orang tua); Gson membacanya sebagai null.
 */
enum class AppCategory(val label: String, val emoji: String) {
    BELAJAR("Belajar", "📚"),
    GAME("Game", "🎮"),
    VIDEO("Video", "▶️"),
    MUSIK("Musik", "🎵"),
    KREATIVITAS("Kreativitas", "🎨"),
    BACA("Baca", "📖"),
    LAINNYA("Lainnya", "✨"),
    ;

    companion object {
        private val gameKeywords = listOf("game", "minecraft", "roblox", "puzzle")
        private val videoKeywords = listOf("video", "youtube", "netflix", "film")
        private val musicKeywords = listOf("music", "musik", "audio", "spotify")
        private val learnKeywords = listOf("calculator", "kalkulator", "learn", "belajar", "educat", "edukasi", "quran", "kamus", "dictionary")
        private val readKeywords = listOf("book", "buku", "baca", "reader")
        private val createKeywords = listOf("camera", "kamera", "photo", "foto", "gallery", "galeri", "paint", "draw", "gambar", "sketch", "kreatif")

        /**
         * Tebakan kategori otomatis dari kategori bawaan Android ([androidCategory], -1 bila tidak ada)
         * dan kata kunci pada package/nama app.
         * Dipakai hanya bila orang tua tidak memilih kategori.
         */
        fun classify(packageName: String, appName: String, androidCategory: Int): AppCategory {
            val text = "$packageName $appName".lowercase()
            fun has(keywords: List<String>) = keywords.any { it in text }
            return when {
                androidCategory == ApplicationInfo.CATEGORY_GAME || has(gameKeywords) -> GAME
                androidCategory == ApplicationInfo.CATEGORY_VIDEO || has(videoKeywords) -> VIDEO
                androidCategory == ApplicationInfo.CATEGORY_AUDIO || has(musicKeywords) -> MUSIK
                has(learnKeywords) -> BELAJAR
                androidCategory == ApplicationInfo.CATEGORY_NEWS || has(readKeywords) -> BACA
                androidCategory == ApplicationInfo.CATEGORY_IMAGE || has(createKeywords) -> KREATIVITAS
                else -> LAINNYA
            }
        }
    }
}
