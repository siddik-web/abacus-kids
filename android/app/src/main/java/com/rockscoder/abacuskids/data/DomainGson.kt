package com.rockscoder.abacuskids.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import com.rockscoder.abacuskids.domain.Track

object DomainGson {
    val gson: Gson = GsonBuilder()
        .registerTypeAdapter(Track::class.java, object : TypeAdapter<Track>() {
            override fun write(out: JsonWriter, value: Track?) {
                if (value == null) out.nullValue() else out.value(value.name.lowercase())
            }

            override fun read(input: JsonReader): Track {
                if (input.peek() == JsonToken.NULL) {
                    input.nextNull()
                    return Track.JUNIOR
                }
                return when (input.nextString().lowercase()) {
                    "senior" -> Track.SENIOR
                    else -> Track.JUNIOR
                }
            }
        })
        .create()

    fun pretty(): Gson = GsonBuilder()
        .registerTypeAdapter(Track::class.java, gson.getAdapter(Track::class.java))
        .setPrettyPrinting()
        .create()
}
