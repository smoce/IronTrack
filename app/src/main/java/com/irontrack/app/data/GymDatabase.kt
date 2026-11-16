package com.irontrack.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Exercise::class, ExerciseSession::class, WorkSet::class],
    version = 2,
    exportSchema = false,
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun dao(): GymDao

    companion object {
        /** v2: routine days on each exercise. Keeps all existing data. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN days INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: GymDatabase? = null

        fun get(context: Context): GymDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymDatabase::class.java,
                    "irontrack.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
