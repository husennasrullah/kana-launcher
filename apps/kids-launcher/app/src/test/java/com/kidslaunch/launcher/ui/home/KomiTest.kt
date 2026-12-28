package com.kidslaunch.launcher.ui.home

import org.junit.Assert.*
import org.junit.Test

class KomiTest {
    @Test fun gazeFollowsTouchWithinBounds() {
        assertEquals(0f, gazeAt(.5f, .5f).x, 0f)
        assertEquals(-1f, gazeAt(-1f, .5f).x, 0f)
        assertEquals(1f, gazeAt(.5f, 2f).y, 0f)
    }
    @Test fun evolutionOnlyOnCrossingAThreshold() {
        for (stars in listOf(1, 5, 15, 30)) {
            assertTrue(evolved(stars, 1))
            assertFalse(evolved(stars, 0))
            assertFalse(evolved(stars + 1, 1))
        }
        assertTrue(evolved(16, 13))
        assertFalse(evolved(7, 1))
    }
    @Test fun celebrateOnlyNewStars() {
        assertEquals(0, com.kidslaunch.launcher.domain.newKomiStars(null, 7))
        assertEquals(0, com.kidslaunch.launcher.domain.newKomiStars(7, 7))
        assertEquals(0, com.kidslaunch.launcher.domain.newKomiStars(7, 5))
        assertEquals(2, com.kidslaunch.launcher.domain.newKomiStars(7, 9))
    }
    @Test fun evolutionBoundaries() {
        val expected = listOf(KomiStage.EGG, KomiStage.BABY, KomiStage.LITTLE, KomiStage.SUPER, KomiStage.COSMIC)
        listOf(0, 1, 5, 15, 30).forEachIndexed { i, stars ->
            assertEquals(expected[i], stageFor(stars))
            if (i > 0) assertEquals(expected[i - 1], stageFor(stars - 1))
        }
        assertEquals(KomiStage.COSMIC, stageFor(100))
    }

    @Test fun onlyUnlockedItemsCanBeWorn() {
        listOf(3, 7, 10, 14, 20).forEachIndexed { i, stars ->
            val item = Accessory.values()[i]
            assertNull(equipped(stars - 1, item.id))
            assertEquals(item, equipped(stars, item.id))
        }
        assertNull(equipped(100, "unknown"))
        assertNull(equipped(100, ""))
    }
}
