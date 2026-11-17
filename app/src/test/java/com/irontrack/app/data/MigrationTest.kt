package com.irontrack.app.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Migration tests that run on the JVM (and therefore in CI). Each test builds a real SQLite
 * database from an exported Room schema (app/schemas), fills it with data, applies the app's
 * migrations and checks that the result matches the newest exported schema and keeps the data.
 */
class MigrationTest {

    private val schemaDir = File("schemas/com.irontrack.app.data.GymDatabase")
    private val latestVersion = schemaDir.listFiles()!!.mapNotNull { it.nameWithoutExtension.toIntOrNull() }.max()
    private lateinit var dbFile: File
    private lateinit var conn: SQLiteConnection

    @Before
    fun open() {
        dbFile = File.createTempFile("migration", ".db")
        dbFile.delete()
        conn = BundledSQLiteDriver().open(dbFile.path)
    }

    @After
    fun close() {
        conn.close()
        dbFile.delete()
    }

    @Test
    fun migrationsCoverEveryVersion() {
        val steps = GymDatabase.ALL_MIGRATIONS.map { it.startVersion to it.endVersion }
        assertEquals((1 until latestVersion).map { it to it + 1 }, steps)
    }

    @Test
    fun migrateFromVersion1() {
        createSchema(1)
        conn.execSQL("INSERT INTO exercises (id, name, muscleGroup, createdAt) VALUES (1, 'Press banca', 'Pecho', 0)")
        insertSessionAndSet()

        migrate(from = 1)

        assertSchema(latestVersion)
        assertEquals(listOf("0"), query("SELECT days FROM exercises"))
        assertKeptSessionAndSet()
    }

    @Test
    fun migrateFromVersion3() {
        createSchema(3)
        conn.execSQL("INSERT INTO exercises (id, name, muscleGroup, createdAt, days) VALUES (1, 'Press banca', 'Pecho', 0, 5)")
        conn.execSQL("INSERT INTO sessions (id, exerciseId, epochDay, note) VALUES (1, 1, 20000, 'nota')")
        conn.execSQL("INSERT INTO sets (id, sessionId, position, reps, weight, done) VALUES (1, 1, 0, 8, 62.5, 0)")

        migrate(from = 3)

        assertSchema(latestVersion)
        assertEquals(listOf("5|WEIGHT"), query("SELECT days, type FROM exercises"))
        assertEquals(listOf("1|1|20000|nota"), query("SELECT id, exerciseId, epochDay, note FROM sessions"))
        assertEquals(listOf("1|1|0|8|62.5|0"), query("SELECT id, sessionId, position, reps, weight, done FROM sets"))
        assertEquals(listOf("0"), query("SELECT COUNT(*) FROM body_weights"))
    }

    @Test
    fun migrateFromVersion2() {
        createSchema(2)
        conn.execSQL("INSERT INTO exercises (id, name, muscleGroup, createdAt, days) VALUES (1, 'Press banca', 'Pecho', 0, 5)")
        insertSessionAndSet()

        migrate(from = 2)

        assertSchema(latestVersion)
        assertEquals(listOf("5|WEIGHT"), query("SELECT days, type FROM exercises"))
        assertKeptSessionAndSet()
    }

    @Test
    fun migrateFromVersion4() {
        createSchema(4)
        conn.execSQL("INSERT INTO exercises (id, name, muscleGroup, createdAt, days, type) VALUES (1, 'sentadilla', 'Piernas', 0, 1, 'WEIGHT')")
        conn.execSQL("INSERT INTO exercises (id, name, muscleGroup, createdAt, days, type) VALUES (2, 'Press banca', 'Pecho', 0, 1, 'WEIGHT')")
        conn.execSQL("INSERT INTO exercises (id, name, muscleGroup, createdAt, days, type) VALUES (3, 'Dominadas', 'Espalda', 0, 1, 'BODYWEIGHT')")
        conn.execSQL("INSERT INTO sessions (id, exerciseId, epochDay, note) VALUES (1, 2, 20000, '')")
        conn.execSQL("INSERT INTO sets (id, sessionId, position, reps, weight, done) VALUES (1, 1, 0, 8, 62.5, 1)")
        conn.execSQL("INSERT INTO body_weights (epochDay, kg) VALUES (20000, 75.5)")

        migrate(from = 4)

        assertSchema(latestVersion)
        // The routine order starts alphabetical (case-insensitive), as the list was sorted before.
        assertEquals(
            listOf("Dominadas|0||", "Press banca|1||", "sentadilla|2||"),
            query("SELECT name, position, equipment, machineSettings FROM exercises ORDER BY position"),
        )
        assertEquals(listOf("8|62.5|1|0.0|0.0|0.0|0"), query("SELECT reps, weight, done, distance, speed, incline, level FROM sets"))
        assertEquals(listOf("75.5"), query("SELECT kg FROM body_weights"))
    }

    private fun insertSessionAndSet() {
        conn.execSQL("INSERT INTO sessions (id, exerciseId, epochDay) VALUES (1, 1, 20000)")
        conn.execSQL("INSERT INTO sets (id, sessionId, position, reps, weight) VALUES (1, 1, 0, 8, 62.5)")
    }

    private fun assertKeptSessionAndSet() {
        assertEquals(listOf("1|1|20000|"), query("SELECT id, exerciseId, epochDay, note FROM sessions"))
        // Sets logged before v3 count as done.
        assertEquals(listOf("1|1|0|8|62.5|1"), query("SELECT id, sessionId, position, reps, weight, done FROM sets"))
    }

    private fun migrate(from: Int) {
        GymDatabase.ALL_MIGRATIONS.filter { it.startVersion >= from }.forEach { it.migrate(conn) }
    }

    private fun schema(version: Int): JSONObject =
        JSONObject(File(schemaDir, "$version.json").readText()).getJSONObject("database")

    private fun createSchema(version: Int) {
        val db = schema(version)
        val entities = db.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            conn.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (j in 0 until indices.length()) {
                conn.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
            }
        }
    }

    /** Compares tables, columns (type, NOT NULL, default, primary key), indices and foreign keys. */
    private fun assertSchema(version: Int) {
        val entities = schema(version).getJSONArray("entities")
        val expectedTables = (0 until entities.length()).map { entities.getJSONObject(it).getString("tableName") }
        val actualTables = query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT IN ('room_master_table', 'android_metadata')",
        )
        assertEquals(expectedTables.sorted(), actualTables.sorted())

        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            val pk = entity.getJSONObject("primaryKey").getJSONArray("columnNames").let { a ->
                (0 until a.length()).map { a.getString(it) }
            }
            val fields = entity.getJSONArray("fields")
            val expectedColumns = (0 until fields.length()).map { j ->
                val f = fields.getJSONObject(j)
                val name = f.getString("columnName")
                listOf(
                    name,
                    f.getString("affinity"),
                    if (f.optBoolean("notNull")) "1" else "0",
                    f.optString("defaultValue", ""),
                    if (name in pk) "1" else "0",
                ).joinToString("|")
            }
            val actualColumns = query(
                "SELECT name, type, \"notnull\", IFNULL(dflt_value, ''), pk > 0 FROM pragma_table_info('$table')",
            )
            assertEquals("columns of $table", expectedColumns.sorted(), actualColumns.sorted())

            val indices = entity.optJSONArray("indices")
            val expectedIndices = (0 until (indices?.length() ?: 0)).map { indices!!.getJSONObject(it).getString("name") }
            val actualIndices = query(
                "SELECT name FROM pragma_index_list('$table') WHERE origin = 'c'",
            )
            assertEquals("indices of $table", expectedIndices.sorted(), actualIndices.sorted())

            val fks = entity.optJSONArray("foreignKeys")?.length() ?: 0
            assertEquals("foreign keys of $table", listOf("$fks"), query("SELECT COUNT(*) FROM pragma_foreign_key_list('$table')"))
        }
    }

    /** Runs a query and returns each row as its columns joined with "|". */
    private fun query(sql: String): List<String> = conn.prepare(sql).use { st ->
        buildList {
            while (st.step()) {
                add((0 until st.getColumnCount()).joinToString("|") { if (st.isNull(it)) "" else st.getText(it) })
            }
        }
    }
}
