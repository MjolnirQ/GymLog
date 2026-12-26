package com.gymlog

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Workout(
    val id: Long,
    val name: String,
    val date: String,
)

data class Exercise(
    val id: Long,
    val name: String,
)

data class ExerciseSet(
    val id: Long,
    val weight: Double,
    val reps: Int,
)

class Database(
    context: Context,
) : SQLiteOpenHelper(context, "workouts.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE workouts (id INTEGER PRIMARY KEY, name TEXT NOT NULL, date TEXT NOT NULL)")
        db.execSQL(
            "CREATE TABLE exercises (id INTEGER PRIMARY KEY, " +
                "workout_id INTEGER NOT NULL REFERENCES workouts(id) ON DELETE CASCADE, name TEXT NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE sets (id INTEGER PRIMARY KEY, " +
                "exercise_id INTEGER NOT NULL REFERENCES exercises(id) ON DELETE CASCADE, weight REAL NOT NULL, reps INTEGER NOT NULL)",
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) = Unit

    fun workouts(): List<Workout> {
        val result = mutableListOf<Workout>()
        readableDatabase.rawQuery("SELECT id, name, date FROM workouts ORDER BY date DESC, id DESC", null).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(Workout(cursor.getLong(0), cursor.getString(1), cursor.getString(2)))
            }
        }
        return result
    }

    fun workout(id: Long): Workout? {
        readableDatabase.rawQuery("SELECT id, name, date FROM workouts WHERE id=?", arrayOf(id.toString())).use { cursor ->
            return if (cursor.moveToFirst()) Workout(cursor.getLong(0), cursor.getString(1), cursor.getString(2)) else null
        }
    }

    fun saveWorkout(
        id: Long?,
        name: String,
        date: String,
    ): Long {
        val values =
            ContentValues().apply {
                put("name", name)
                put("date", date)
            }
        return if (id == null) {
            writableDatabase.insertOrThrow("workouts", null, values)
        } else {
            writableDatabase.update("workouts", values, "id=?", arrayOf(id.toString()))
            id
        }
    }

    fun exercises(workoutId: Long): List<Exercise> {
        val result = mutableListOf<Exercise>()
        readableDatabase
            .rawQuery(
                "SELECT id, name FROM exercises WHERE workout_id=? ORDER BY id",
                arrayOf(workoutId.toString()),
            ).use { cursor ->
                while (cursor.moveToNext()) result.add(Exercise(cursor.getLong(0), cursor.getString(1)))
            }
        return result
    }

    fun exerciseNames(): List<String> {
        val result = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT DISTINCT name FROM exercises ORDER BY name", null).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.getString(0))
        }
        return result
    }

    fun addExercise(
        workoutId: Long,
        name: String,
    ) {
        val values =
            ContentValues().apply {
                put("workout_id", workoutId)
                put("name", name)
            }
        writableDatabase.insertOrThrow("exercises", null, values)
    }

    fun sets(exerciseId: Long): List<ExerciseSet> {
        val result = mutableListOf<ExerciseSet>()
        readableDatabase
            .rawQuery(
                "SELECT id, weight, reps FROM sets WHERE exercise_id=? ORDER BY id",
                arrayOf(exerciseId.toString()),
            ).use { cursor ->
                while (cursor.moveToNext()) result.add(ExerciseSet(cursor.getLong(0), cursor.getDouble(1), cursor.getInt(2)))
            }
        return result
    }

    fun saveSet(
        exerciseId: Long,
        id: Long?,
        weight: Double,
        reps: Int,
    ) {
        val values =
            ContentValues().apply {
                put("exercise_id", exerciseId)
                put("weight", weight)
                put("reps", reps)
            }
        if (id == null) {
            writableDatabase.insertOrThrow("sets", null, values)
        } else {
            writableDatabase.update("sets", values, "id=?", arrayOf(id.toString()))
        }
    }

    fun deleteWorkout(id: Long) = delete("workouts", id)

    fun deleteExercise(id: Long) = delete("exercises", id)

    fun deleteSet(id: Long) = delete("sets", id)

    private fun delete(
        table: String,
        id: Long,
    ) {
        writableDatabase.delete(table, "id=?", arrayOf(id.toString()))
    }
}
