package com.kidslaunch.launcher.ui.home

import com.kidslaunch.launcher.domain.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScreenTest {
    @Test
    fun gridColumns_twoForUpToSixApps_threeForSevenOrMore() {
        assertEquals(2, gridColumns(0))
        assertEquals(2, gridColumns(1))
        assertEquals(2, gridColumns(6))
        assertEquals(3, gridColumns(7))
        assertEquals(3, gridColumns(20))
    }

    private fun app(name: String, category: AppCategory) = HomeApp("pkg.$name", name, null, null, category)

    @Test
    fun groupByCategory_emptyList_givesNoGroups() {
        assertTrue(groupByCategory(emptyList()).isEmpty())
    }

    @Test
    fun groupByCategory_followsEnumOrder_andSkipsEmptyCategories() {
        val groups = groupByCategory(
            listOf(
                app("Jam", AppCategory.LAINNYA),
                app("Minecraft", AppCategory.GAME),
                app("Kalkulator", AppCategory.BELAJAR),
            ),
        )
        assertEquals(listOf(AppCategory.BELAJAR, AppCategory.GAME, AppCategory.LAINNYA), groups.map { it.first })
    }

    @Test
    fun groupByCategory_sortsAppsByNameIgnoringCase() {
        val groups = groupByCategory(
            listOf(
                app("zebra", AppCategory.GAME),
                app("Apel", AppCategory.GAME),
                app("budi", AppCategory.GAME),
            ),
        )
        assertEquals(listOf("Apel", "budi", "zebra"), groups.single().second.map { it.appName })
    }
}
