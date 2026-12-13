package com.dontscrol.app.monitor

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.PowerManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.dontscrol.app.data.AppDb
import com.dontscrol.app.data.Apps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Counts vertical swipes in monitored short-form video apps using accessibility scroll events
 * without inspecting screen content.
 */
class SwipeAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activePkg: String? = null
    private var lastSwitchMs = 0L
    private var lastSwipeMs = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        if (Apps.byPkg[pkg] == null) return

        val now = System.currentTimeMillis()
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                if (pkg != activePkg) {
                    activePkg = pkg
                    lastSwitchMs = now
                }
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                val cls = event.className?.toString().orEmpty()
                if (cls.contains("SeekBar", ignoreCase = true) || cls.contains("ProgressBar", ignoreCase = true)) {
                    return
                }
                if (!getSystemService(PowerManager::class.java).isInteractive) return
                if (now - lastSwitchMs < APP_SWITCH_SETTLE_MS) return
                if (isHorizontalOnlyScroll(event)) {
                    Log.d(TAG, "skip horizontal pkg=$pkg cls=$cls")
                    return
                }
                if (now - lastSwipeMs < SWIPE_COOLDOWN_MS) return

                lastSwipeMs = now
                val dy = if (Build.VERSION.SDK_INT >= 28) event.scrollDeltaY else 0
                val dx = if (Build.VERSION.SDK_INT >= 28) event.scrollDeltaX else 0
                Log.d(TAG, "count swipe pkg=$pkg cls=$cls dy=$dy dx=$dx y=${event.scrollY} from=${event.fromIndex} to=${event.toIndex}")

                scope.launch {
                    runCatching {
                        val dao = AppDb.get(applicationContext).dao()
                        val day = LocalDate.now().toString()
                        dao.ensureRow(day, pkg)
                        dao.addSwipe(day, pkg)
                        LimitEnforcer.check(applicationContext, dao, day)
                    }
                }
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun isHorizontalOnlyScroll(event: AccessibilityEvent): Boolean {
        if (Build.VERSION.SDK_INT >= 28) {
            if (event.scrollDeltaY != 0) return false
            if (event.scrollDeltaX != 0) return true
        }
        return event.maxScrollX > 0 && event.maxScrollY == 0
    }

    private companion object {
        const val TAG = "DontscrolSwipe"
        const val APP_SWITCH_SETTLE_MS = 300L
        const val SWIPE_COOLDOWN_MS = 750L
    }
}
