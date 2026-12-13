package com.dontscrol.app.monitor

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dontscrol.app.data.*
import com.dontscrol.app.ui.BlockActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Shared enforcement helper for daily swipe limits: sends 50/80/100% warnings and launches BlockActivity.
 */
object LimitEnforcer {
    private val mutex = kotlinx.coroutines.sync.Mutex()
    private var notifiedDay = ""
    private val notified = mutableSetOf<Int>()
    private var lastBlock = 0L

    suspend fun check(context: Context, dao: UsageDao, day: String) {
        val total = Apps.totalSwipes(dao.get(day))
        val limit = context.applicationContext.limitFlow().first().coerceAtLeast(1)
        val pct = total * 100 / limit
        val now = System.currentTimeMillis()
        var shouldBlock = false

        mutex.lock()
        try {
            if (day != notifiedDay) {
                notifiedDay = day
                notified.clear()
                dao.purgeBefore(LocalDate.now().minusDays(90).toString())
            }
            for (t in listOf(50, 80, 100)) {
                if (pct >= t && notified.add(t)) warn(context, t, total, limit)
            }
            if (total >= limit && now - lastBlock > 3000) {
                lastBlock = now
                shouldBlock = true
            }
        } finally {
            mutex.unlock()
        }

        if (shouldBlock) {
            context.startActivity(
                Intent(context, BlockActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra("count", total)
                    .putExtra("limit", limit)
            )
        }
    }

    private fun warn(context: Context, pct: Int, total: Int, limit: Int) {
        if (ContextCompat.checkSelfPermission(context, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED
            && android.os.Build.VERSION.SDK_INT >= 33) return
        val text = if (pct >= 100) "Limit reached ($total/$limit). Time to stop." else "$pct% of today's limit used ($total/$limit)."
        runCatching {
            NotificationManagerCompat.from(context).notify(
                100 + pct,
                NotificationCompat.Builder(context, "alerts")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Dontscrol")
                    .setContentText(text)
                    .build()
            )
        }
    }
}

/**
 * Polls foreground-app events via UsageStatsManager to track active app and enforce the swipe limit.
 */
class MonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var current: String? = null
    private var lastQuery = System.currentTimeMillis()
    private var lastTick = System.currentTimeMillis()

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        startForeground(1, NotificationCompat.Builder(this, "monitor")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Dontscrol").setContentText("Keeping count").setOngoing(true).build())
        if (job == null) job = scope.launch { while (isActive) { runCatching { tick() }; delay(2000) } }
        return START_STICKY
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    @Suppress("DEPRECATION")
    private suspend fun tick() {
        val now = System.currentTimeMillis()
        val dt = (now - lastTick).coerceIn(0, 5000); lastTick = now
        val um = getSystemService(UsageStatsManager::class.java)
        val ev = um.queryEvents(lastQuery, now); val e = UsageEvents.Event()
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) current = e.packageName
            else if (e.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND && current == e.packageName) current = null
        }
        lastQuery = now
        if (!getSystemService(PowerManager::class.java).isInteractive) return
        val pkg = current ?: return
        if (Apps.byPkg[pkg] == null) return

        val dao = AppDb.get(this).dao()
        val day = LocalDate.now().toString()
        dao.ensureRow(day, pkg)
        dao.addMillis(day, pkg, dt)
        LimitEnforcer.check(this, dao, day)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) c.startForegroundService(Intent(c, MonitorService::class.java))
    }
}
