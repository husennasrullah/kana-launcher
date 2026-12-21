package com.kidslaunch.launcher.data.remote

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kidslaunch.launcher.data.remote.dto.RemoteCommandDto
import org.junit.Assert.*
import org.junit.Test

class CommandPayloadParsingTest {
    private val gson = Gson()
    private fun command(type: String, payload: String) =
        """{"id":"cmd","commandType":"$type","payload":$payload,"status":"PENDING","createdAt":"2026-11-11T00:00:00Z","deliveredAt":null,"executedAt":null}"""

    @Test fun `lock and unlock accept null payload`() {
        for (type in listOf("LOCK_NOW", "UNLOCK")) {
            val dto = gson.fromJson(command(type, "null"), RemoteCommandDto::class.java)
            assertNull(dto.payload)
            assertEquals(type, dto.commandType.name)
        }
    }

    @Test fun `mixed command queue preserves object payloads and nulls`() {
        val json = "[" + listOf(command("LOCK_NOW", "null"), command("SEND_MESSAGE", """{"message":"Halo"}"""), command("EXTEND_TIME", """{"minutes":15}""")).joinToString(",") + "]"
        val commands: List<RemoteCommandDto> = gson.fromJson(json, object : TypeToken<List<RemoteCommandDto>>() {}.type)
        assertNull(commands[0].payload)
        assertEquals("Halo", commands[1].payload?.get("message")?.asString)
        assertEquals(15, commands[2].payload?.get("minutes")?.asInt)
    }
}
