package com.regain.personal.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class RegainDbHelper(context: Context) : SQLiteOpenHelper(context, "regain_local.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE app_limit (
                package_name TEXT PRIMARY KEY,
                app_name TEXT NOT NULL,
                daily_limit_minutes INTEGER NOT NULL DEFAULT 0,
                is_always_blocked INTEGER NOT NULL DEFAULT 0,
                is_productive_allowed INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE focus_schedule (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                start_hour INTEGER NOT NULL,
                start_minute INTEGER NOT NULL,
                end_hour INTEGER NOT NULL,
                end_minute INTEGER NOT NULL,
                days_mask INTEGER NOT NULL DEFAULT 127,
                enabled INTEGER NOT NULL DEFAULT 1,
                is_strict INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE daily_study_goal (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                subject_name TEXT NOT NULL,
                target_minutes INTEGER NOT NULL,
                color_hex INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE study_stamp (
                date_str TEXT PRIMARY KEY,
                minutes_studied INTEGER NOT NULL DEFAULT 0,
                sessions_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        // Seed sensible defaults
        val defaultSubjects = listOf(
            Triple("Deep Work", 60, 0xFFCAEDC2),
            Triple("Reading", 30, 0xFF80D8FF),
            Triple("Coding / Practice", 45, 0xFFFFD54F)
        )
        for ((name, target, color) in defaultSubjects) {
            db.insert("daily_study_goal", null, ContentValues().apply {
                put("subject_name", name)
                put("target_minutes", target)
                put("color_hex", color)
            })
        }

        db.insert("focus_schedule", null, ContentValues().apply {
            put("name", "Morning Deep Focus")
            put("start_hour", 9)
            put("start_minute", 0)
            put("end_hour", 12)
            put("end_minute", 0)
            put("days_mask", 62) // Mon-Fri
            put("enabled", 0)
            put("is_strict", 0)
        })
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}
