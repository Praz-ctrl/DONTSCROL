package com.dontscrol.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Monitored apps. avgSec is kept for reference; active counting uses per-swipe events. */
data class MonitoredApp(val pkg: String, val label: String, val avgSec: Int)

object Apps {
    val all = listOf(
        MonitoredApp("com.instagram.android", "Instagram", 25),
        MonitoredApp("com.zhiliaoapp.musically", "TikTok", 30),
        MonitoredApp("com.ss.android.ugc.trill", "TikTok", 30),
        MonitoredApp("com.google.android.youtube", "YouTube", 30),
    )
    val byPkg = all.associateBy { it.pkg }

    fun totalSwipes(rows: List<Usage>): Int = rows.sumOf { it.swipes }

    fun swipesByLabel(rows: List<Usage>): Map<String, Int> =
        rows.groupBy { byPkg[it.pkg]?.label ?: it.pkg }.mapValues { totalSwipes(it.value) }
}

@Entity(tableName = "usage", primaryKeys = ["day", "pkg"])
data class Usage(val day: String, val pkg: String, val millis: Long = 0L, val swipes: Int = 0)

@Dao
interface UsageDao {
    @Query("SELECT * FROM usage WHERE day = :day") fun observe(day: String): Flow<List<Usage>>
    @Query("SELECT * FROM usage WHERE day = :day") suspend fun get(day: String): List<Usage>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(u: Usage)
    @Query("INSERT OR IGNORE INTO usage (day, pkg, millis, swipes) VALUES (:day, :pkg, 0, 0)")
    suspend fun ensureRow(day: String, pkg: String)
    @Query("UPDATE usage SET millis = millis + :dt WHERE day = :day AND pkg = :pkg")
    suspend fun addMillis(day: String, pkg: String, dt: Long)
    @Query("UPDATE usage SET swipes = swipes + 1 WHERE day = :day AND pkg = :pkg")
    suspend fun addSwipe(day: String, pkg: String)
    @Query("DELETE FROM usage WHERE day < :cutoff") suspend fun purgeBefore(cutoff: String)
}

@Database(entities = [Usage::class], version = 2, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): UsageDao
    companion object {
        @Volatile private var inst: AppDb? = null
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usage ADD COLUMN swipes INTEGER NOT NULL DEFAULT 0")
            }
        }
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "dontscrol.db")
                .addMigrations(MIGRATION_1_2)
                .build().also { inst = it }
        }
    }
}

private val Context.ds by preferencesDataStore("settings")
private val LIMIT = intPreferencesKey("daily_limit")

fun Context.limitFlow(): Flow<Int> = ds.data.map { it[LIMIT] ?: 40 }
suspend fun Context.setLimit(n: Int) { ds.edit { it[LIMIT] = n } }
