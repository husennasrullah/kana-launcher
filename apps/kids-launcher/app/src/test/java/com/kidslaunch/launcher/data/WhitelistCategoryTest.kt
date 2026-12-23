package com.kidslaunch.launcher.data

import com.google.gson.Gson
import com.kidslaunch.launcher.data.remote.dto.WhitelistedAppDto
import com.kidslaunch.shared.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhitelistCategoryTest {
    private fun parse(category: String) =
        Gson().fromJson("""{"id":"1","packageName":"a.b","appName":"A","isEnabled":true$category}""", WhitelistedAppDto::class.java).category

    @Test
    fun `AUTO, nilai asing, dan server lama berarti tebakan otomatis`() {
        assertEquals(AppCategory.BACA, parse(""","category":"BACA""""))
        assertNull(parse(""","category":"AUTO""""))
        assertNull(parse(""","category":"BARU""""))
        assertNull(parse(""))
    }
}
