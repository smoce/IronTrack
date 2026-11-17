package com.irontrack.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL

@Database(
    entities = [Exercise::class, ExerciseSession::class, WorkSet::class, BodyWeight::class],
    version = 5,
    exportSchema = true,
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun dao(): GymDao

    companion object {
        /** v2: routine days on each exercise. Keeps all existing data. */
        val MIGRATION_1_2: Migration = SqlMigration(
            1, 2,
            "ALTER TABLE exercises ADD COLUMN days INTEGER NOT NULL DEFAULT 0",
        )

        /**
         * v3: a note per session and a "done" flag per set. Sets stored before this version were
         * logged by hand, so they are marked as done.
         */
        val MIGRATION_2_3: Migration = SqlMigration(
            2, 3,
            "ALTER TABLE sessions ADD COLUMN note TEXT NOT NULL DEFAULT ''",
            "ALTER TABLE sets ADD COLUMN done INTEGER NOT NULL DEFAULT 0",
            "UPDATE sets SET done = 1",
        )

        /** v4: exercise type (weight, bodyweight, time) and a body weight log. */
        val MIGRATION_3_4: Migration = SqlMigration(
            3, 4,
            "ALTER TABLE exercises ADD COLUMN type TEXT NOT NULL DEFAULT 'WEIGHT'",
            "CREATE TABLE IF NOT EXISTS `body_weights` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`epochDay` INTEGER NOT NULL, `kg` REAL NOT NULL)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_body_weights_epochDay` ON `body_weights` (`epochDay`)",
        )

        /**
         * v5: equipment, routine order and machine settings per exercise; cardio fields per set.
         * The initial order is alphabetical, as the list was sorted before.
         */
        val MIGRATION_4_5: Migration = SqlMigration(
            4, 5,
            "ALTER TABLE exercises ADD COLUMN equipment TEXT NOT NULL DEFAULT ''",
            "ALTER TABLE exercises ADD COLUMN position INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE exercises ADD COLUMN machineSettings TEXT NOT NULL DEFAULT ''",
            "UPDATE exercises SET position = (SELECT COUNT(*) FROM exercises e2 " +
                "WHERE e2.name COLLATE NOCASE < exercises.name " +
                "OR (e2.name COLLATE NOCASE = exercises.name AND e2.id < exercises.id))",
            "ALTER TABLE sets ADD COLUMN distance REAL NOT NULL DEFAULT 0",
            "ALTER TABLE sets ADD COLUMN speed REAL NOT NULL DEFAULT 0",
            "ALTER TABLE sets ADD COLUMN incline REAL NOT NULL DEFAULT 0",
            "ALTER TABLE sets ADD COLUMN level INTEGER NOT NULL DEFAULT 0",
        )

        val ALL_MIGRATIONS: Array<Migration> =
            arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)

        @Volatile
        private var instance: GymDatabase? = null

        fun get(context: Context): GymDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymDatabase::class.java,
                    "irontrack.db",
                ).addMigrations(*ALL_MIGRATIONS).build().also { instance = it }
            }
    }
}

/**
 * A migration made of plain SQL statements. It runs both on Android's SupportSQLite API (the app)
 * and on a driver connection (the JVM migration tests in MigrationTest).
 */
class SqlMigration(from: Int, to: Int, private vararg val statements: String) : Migration(from, to) {
    override fun migrate(db: SupportSQLiteDatabase) = statements.forEach(db::execSQL)
    override fun migrate(connection: SQLiteConnection) = statements.forEach(connection::execSQL)
}
