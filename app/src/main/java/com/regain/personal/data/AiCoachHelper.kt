package com.regain.personal.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.util.Calendar

class AiCoachHelper(private val context: Context) {

    private fun ensureDbFile(): File {
        val dbFile = File(context.filesDir, "AICoach.db")
        if (!dbFile.exists()) {
            context.assets.open("AICoach.db").use { input ->
                dbFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        return dbFile
    }

    private fun currentTimeBucket(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "morning"
            in 12..16 -> "afternoon"
            in 17..20 -> "evening"
            else -> "night"
        }
    }

    fun getRandomCoachMessage(category: String? = null): String {
        return try {
            val dbFile = ensureDbFile()
            val db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            db.use {
                val bucket = currentTimeBucket()
                val args = mutableListOf<String>()
                val where = StringBuilder("WHERE (time_of_day_bucket = ? OR time_of_day_bucket = '')")
                args.add(bucket)
                if (!category.isNullOrBlank()) {
                    where.append(" AND ai_response_category = ?")
                    args.add(category)
                }
                it.rawQuery(
                    "SELECT ai_response FROM AICoachResponseData $where ORDER BY RANDOM() LIMIT 1",
                    args.toTypedArray()
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)
                    } else {
                        "Take a mindful breath. You are in control of your attention."
                    }
                }
            }
        } catch (_: Exception) {
            "Take a mindful breath. You are in control of your attention."
        }
    }
}
