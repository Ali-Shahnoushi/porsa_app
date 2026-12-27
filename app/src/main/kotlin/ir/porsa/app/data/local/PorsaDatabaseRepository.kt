package ir.porsa.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import ir.porsa.app.domain.model.InProgressSession
import ir.porsa.app.domain.model.TestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PorsaDatabaseRepository(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    private val json = Json { ignoreUnknownKeys = true }

    private val _sessions = MutableStateFlow<List<InProgressSession>>(emptyList())
    val sessionsFlow: Flow<List<InProgressSession>> = _sessions.asStateFlow()

    private val _results = MutableStateFlow<List<TestResult>>(emptyList())
    val resultsFlow: Flow<List<TestResult>> = _results.asStateFlow()

    init {
        refreshAllSync()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS in_progress_sessions (
                test_id TEXT PRIMARY KEY,
                current_index INTEGER NOT NULL,
                answers_json TEXT NOT NULL,
                remaining_seconds INTEGER,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS test_results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                test_id TEXT NOT NULL,
                result_json TEXT NOT NULL,
                completed_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    suspend fun saveSession(session: InProgressSession) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("test_id", session.testId)
            put("current_index", session.currentQuestionIndex)
            put("answers_json", json.encodeToString(session.answers))
            if (session.remainingSeconds != null) {
                put("remaining_seconds", session.remainingSeconds)
            } else {
                putNull("remaining_seconds")
            }
            put("updated_at", session.updatedAtMillis)
        }
        writableDatabase.insertWithOnConflict(
            "in_progress_sessions",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE,
        )
        refreshSessionsSync()
    }

    suspend fun getSession(testId: String): InProgressSession? = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery(
            "SELECT test_id, current_index, answers_json, remaining_seconds, updated_at FROM in_progress_sessions WHERE test_id = ?",
            arrayOf(testId),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@withContext null
            val answersMap = runCatching {
                json.decodeFromString<Map<Int, Int>>(cursor.getString(2))
            }.getOrDefault(emptyMap())
            val rem = if (cursor.isNull(3)) null else cursor.getInt(3)
            InProgressSession(
                testId = cursor.getString(0),
                currentQuestionIndex = cursor.getInt(1),
                answers = answersMap,
                remainingSeconds = rem,
                updatedAtMillis = cursor.getLong(4),
            )
        }
    }

    suspend fun deleteSession(testId: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("in_progress_sessions", "test_id = ?", arrayOf(testId))
        refreshSessionsSync()
    }

    suspend fun insertResult(result: TestResult): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("test_id", result.testId)
            put("result_json", json.encodeToString(result))
            put("completed_at", result.completedAtMillis)
        }
        val rowId = writableDatabase.insert("test_results", null, values)
        if (rowId > 0) {
            val withId = result.copy(id = rowId)
            val updateValues = ContentValues().apply {
                put("result_json", json.encodeToString(withId))
            }
            writableDatabase.update("test_results", updateValues, "id = ?", arrayOf(rowId.toString()))
        }
        refreshResultsSync()
        rowId
    }

    suspend fun getResultById(id: Long): TestResult? = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery(
            "SELECT result_json FROM test_results WHERE id = ?",
            arrayOf(id.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@withContext null
            runCatching { json.decodeFromString<TestResult>(cursor.getString(0)) }.getOrNull()
        }
    }

    suspend fun clearAllUserData() = withContext(Dispatchers.IO) {
        writableDatabase.delete("in_progress_sessions", null, null)
        writableDatabase.delete("test_results", null, null)
        refreshAllSync()
    }

    private fun refreshAllSync() {
        refreshSessionsSync()
        refreshResultsSync()
    }

    private fun refreshSessionsSync() {
        val list = mutableListOf<InProgressSession>()
        readableDatabase.rawQuery(
            "SELECT test_id, current_index, answers_json, remaining_seconds, updated_at FROM in_progress_sessions ORDER BY updated_at DESC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val answersMap = runCatching {
                    json.decodeFromString<Map<Int, Int>>(cursor.getString(2))
                }.getOrDefault(emptyMap())
                val rem = if (cursor.isNull(3)) null else cursor.getInt(3)
                list.add(
                    InProgressSession(
                        testId = cursor.getString(0),
                        currentQuestionIndex = cursor.getInt(1),
                        answers = answersMap,
                        remainingSeconds = rem,
                        updatedAtMillis = cursor.getLong(4),
                    ),
                )
            }
        }
        _sessions.value = list
    }

    private fun refreshResultsSync() {
        val list = mutableListOf<TestResult>()
        readableDatabase.rawQuery(
            "SELECT id, result_json FROM test_results ORDER BY completed_at DESC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                runCatching {
                    json.decodeFromString<TestResult>(cursor.getString(1)).copy(id = id)
                }.getOrNull()?.let { list.add(it) }
            }
        }
        _results.value = list
    }

    companion object {
        private const val DB_NAME = "porsa_psychometry.db"
        private const val DB_VERSION = 1
    }
}
