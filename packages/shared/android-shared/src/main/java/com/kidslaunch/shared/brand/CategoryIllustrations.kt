package com.kidslaunch.shared.brand

import androidx.annotation.DrawableRes
import com.kidslaunch.shared.AppCategory
import com.kidslaunch.shared.R

@get:DrawableRes
val AppCategory.illustrationRes: Int
    get() = when (this) {
        AppCategory.BELAJAR -> R.drawable.category_belajar
        AppCategory.GAME -> R.drawable.category_game
        AppCategory.VIDEO -> R.drawable.category_video
        AppCategory.MUSIK -> R.drawable.category_musik
        AppCategory.KREATIVITAS -> R.drawable.category_kreativitas
        AppCategory.BACA -> R.drawable.category_baca
        AppCategory.LAINNYA -> R.drawable.category_lainnya
    }
