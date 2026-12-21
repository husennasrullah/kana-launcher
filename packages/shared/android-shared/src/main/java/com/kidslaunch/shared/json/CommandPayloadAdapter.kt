package com.kidslaunch.shared.json

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter

/** Apply with @JsonAdapter (nullSafe=true) so JSON null becomes Kotlin null. */
class CommandPayloadAdapter : TypeAdapter<JsonObject>() {
    private val elements = Gson().getAdapter(JsonElement::class.java)
    override fun read(reader: JsonReader): JsonObject = elements.read(reader).asJsonObject
    override fun write(writer: JsonWriter, value: JsonObject?) = elements.write(writer, value)
}
