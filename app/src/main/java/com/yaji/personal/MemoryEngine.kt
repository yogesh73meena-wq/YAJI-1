package com.yaji.personal

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class YajiMemory(
    val id: Long,
    val text: String,
    val createdAt: Long
)

class MemoryEngine(context: Context) {

    private val prefs = context.getSharedPreferences(
        "yaji_personal_memory",
        Context.MODE_PRIVATE
    )

    fun save(text: String): Boolean {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return false

        val memories = readAll().toMutableList()
        memories.add(
            YajiMemory(
                id = System.currentTimeMillis(),
                text = cleanText,
                createdAt = System.currentTimeMillis()
            )
        )

        return writeAll(memories)
    }

    fun search(query: String): List<YajiMemory> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return readAll()

        return readAll().filter {
            it.text.contains(cleanQuery, ignoreCase = true)
        }
    }

    fun readAll(): List<YajiMemory> {
        val result = mutableListOf<YajiMemory>()
        val json = prefs.getString("memories", "[]") ?: "[]"

        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                result.add(
                    YajiMemory(
                        id = item.optLong("id"),
                        text = item.optString("text"),
                        createdAt = item.optLong("createdAt")
                    )
                )
            }
        } catch (_: Exception) {
        }

        return result.sortedByDescending { it.createdAt }
    }

    fun delete(id: Long): Boolean {
        return writeAll(readAll().filterNot { it.id == id })
    }

    private fun writeAll(memories: List<YajiMemory>): Boolean {
        val array = JSONArray()

        memories.forEach {
            array.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("text", it.text)
                    put("createdAt", it.createdAt)
                }
            )
        }

        return prefs.edit()
            .putString("memories", array.toString())
            .commit()
    }
}
