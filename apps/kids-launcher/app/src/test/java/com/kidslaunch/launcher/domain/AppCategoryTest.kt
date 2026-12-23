package com.kidslaunch.launcher.domain

import com.kidslaunch.shared.AppCategory
import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryTest {
    private fun classify(pkg: String, name: String = "", cat: Int = ApplicationInfo.CATEGORY_UNDEFINED) =
        AppCategory.classify(pkg, name, cat)

    @Test
    fun androidCategory_isUsedWhenNoKeywordMatches() {
        assertEquals(AppCategory.GAME, classify("com.x.a", cat = ApplicationInfo.CATEGORY_GAME))
        assertEquals(AppCategory.VIDEO, classify("com.x.a", cat = ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(AppCategory.MUSIK, classify("com.x.a", cat = ApplicationInfo.CATEGORY_AUDIO))
        assertEquals(AppCategory.KREATIVITAS, classify("com.x.a", cat = ApplicationInfo.CATEGORY_IMAGE))
        assertEquals(AppCategory.BACA, classify("com.x.a", cat = ApplicationInfo.CATEGORY_NEWS))
    }

    @Test
    fun keywords_matchPackageAndAppName_caseInsensitive() {
        assertEquals(AppCategory.GAME, classify("com.mojang.minecraftpe", "Minecraft"))
        assertEquals(AppCategory.VIDEO, classify("com.google.android.youtube.kids", "YouTube Kids"))
        assertEquals(AppCategory.MUSIK, classify("com.x.a", "Pemutar MUSIK"))
        assertEquals(AppCategory.BELAJAR, classify("com.vivo.calculator", "Kalkulator"))
        assertEquals(AppCategory.BACA, classify("com.x.reader", "Buku Cerita"))
        assertEquals(AppCategory.KREATIVITAS, classify("com.android.camera", "Kamera"))
    }

    @Test
    fun unknownApp_fallsBackToLainnya() {
        assertEquals(AppCategory.LAINNYA, classify("com.android.deskclock", "Jam"))
    }

    @Test
    fun gameCategory_winsOverCreativeKeyword() {
        assertEquals(AppCategory.GAME, classify("com.x.paint", "Paint Game", ApplicationInfo.CATEGORY_GAME))
    }

    @Test
    fun displayOrder_endsWithLainnya() {
        assertEquals(AppCategory.LAINNYA, AppCategory.entries.last())
    }
}
