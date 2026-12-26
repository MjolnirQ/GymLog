package com.gymlog

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Database(context: Context) : SQLiteOpenHelper(context, "gymlog.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) { db.setForeignKeyConstraintsEnabled(true) }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE workouts (id INTEGER PRIMARY KEY, name TEXT NOT NULL, date TEXT NOT NULL)")
        db.execSQL("CREATE TABLE exercises (id INTEGER PRIMARY KEY, workout_id INTEGER NOT NULL REFERENCES workouts(id) ON DELETE CASCADE, name TEXT NOT NULL)")
        db.execSQL("CREATE TABLE sets (id INTEGER PRIMARY KEY, exercise_id INTEGER NOT NULL REFERENCES exercises(id) ON DELETE CASCADE, weight REAL NOT NULL, reps INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun insert(table: String, values: ContentValues): Long = writableDatabase.insertOrThrow(table, null, values)
    fun update(table: String, id: Long, values: ContentValues) { writableDatabase.update(table, values, "id=?", arrayOf(id.toString())) }
    fun delete(table: String, id: Long) { writableDatabase.delete(table, "id=?", arrayOf(id.toString())) }
}
