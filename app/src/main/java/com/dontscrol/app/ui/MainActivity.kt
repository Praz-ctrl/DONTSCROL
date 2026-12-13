package com.dontscrol.app.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dontscrol.app.data.AppDb
import com.dontscrol.app.data.Apps
import com.dontscrol.app.data.limitFlow
import com.dontscrol.app.data.setLimit
import com.dontscrol.app.monitor.MonitorService
import com.dontscrol.app.monitor.SwipeAccessibilityService
import com.dontscrol.app.ui.components.CheckBadgeIcon
import com.dontscrol.app.ui.components.HomeNavIcon
import com.dontscrol.app.ui.components.LimitsNavIcon
import com.dontscrol.app.ui.components.ShieldPrivacyIcon
import com.dontscrol.app.ui.theme.DontscrolTheme
import com.dontscrol.app.ui.theme.usageAccentColor
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            DontscrolTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Root()
                }
            }
        }
    }
}

object Perms {
    @Suppress("DEPRECATION")
    fun usage(c: Context) = c.getSystemService(AppOpsManager::class.java)
        .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED

    fun overlay(c: Context) = Settings.canDrawOverlays(c)

    fun accessibility(c: Context): Boolean {
        val am = c.getSystemService(AccessibilityManager::class.java)
        val expected = SwipeAccessibilityService::class.java.name
        val enabledByManager = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.let { si -> si.packageName == c.packageName && si.name == expected } }
        if (enabledByManager) return true
        val setting = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return setting.split(':').any {
            it.equals("${c.packageName}/$expected", ignoreCase = true) ||
                it.equals("${c.packageName}/.monitor.SwipeAccessibilityService", ignoreCase = true)
        }
    }

    fun ok(c: Context) = usage(c) && overlay(c) && accessibility(c)
}

private fun hasNotificationPermission(c: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(c, "android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED

@Composable
fun Root() {
    val ctx = LocalContext.current
    var ready by remember { mutableStateOf(Perms.ok(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                ready = Perms.ok(ctx)
                if (ready) ctx.startForegroundService(Intent(ctx, MonitorService::class.java))
            }
        }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    if (ready) MainTabs() else Onboarding()
}

@Composable
fun Onboarding() {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var usageGranted by remember { mutableStateOf(Perms.usage(ctx)) }
    var overlayGranted by remember { mutableStateOf(Perms.overlay(ctx)) }
    var accessibilityGranted by remember { mutableStateOf(Perms.accessibility(ctx)) }
    var notifGranted by remember { mutableStateOf(hasNotificationPermission(ctx)) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted || hasNotificationPermission(ctx)
    }

    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                usageGranted = Perms.usage(ctx)
                overlayGranted = Perms.overlay(ctx)
                accessibilityGranted = Perms.accessibility(ctx)
                notifGranted = hasNotificationPermission(ctx)
            }
        }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }

    OnboardingContent(
        usageGranted = usageGranted,
        overlayGranted = overlayGranted,
        accessibilityGranted = accessibilityGranted,
        notifGranted = notifGranted,
        onAllowUsage = { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
        onAllowOverlay = {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
        },
        onAllowAccessibility = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
        onAllowNotif = {
            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch("android.permission.POST_NOTIFICATIONS")
        }
    )
}

@Composable
private fun OnboardingContent(
    usageGranted: Boolean,
    overlayGranted: Boolean,
    accessibilityGranted: Boolean,
    notifGranted: Boolean,
    onAllowUsage: () -> Unit,
    onAllowOverlay: () -> Unit,
    onAllowAccessibility: () -> Unit,
    onAllowNotif: () -> Unit
) {
    val requiredGrantedCount = listOf(usageGranted, overlayGranted, accessibilityGranted).count { it }
    val progress by animateFloatAsState(
        targetValue = requiredGrantedCount / 3f,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "onboardingProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(99.dp)
            ) {
                Text(
                    text = "Digital wellbeing",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Welcome to Dontscrol",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "A gentle pause before endless feeds take over your day. Enable these permissions to get started.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Setup progress",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$requiredGrantedCount of 3 granted",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .semantics { contentDescription = "$requiredGrantedCount of 3 required permissions granted" },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        PermRow(
            title = "Usage access",
            why = "Lets Dontscrol know when Instagram, TikTok, or YouTube is open.",
            done = usageGranted,
            onClick = onAllowUsage
        )
        PermRow(
            title = "Display over other apps",
            why = "Shows a calm break screen when you reach your daily limit.",
            done = overlayGranted,
            onClick = onAllowOverlay
        )
        PermRow(
            title = "Swipe detection",
            why = "Counts each vertical video swipe right away via Accessibility.",
            done = accessibilityGranted,
            onClick = onAllowAccessibility
        )
        PermRow(
            title = "Notifications (optional)",
            why = "Sends gentle check-ins at 50%, 80%, and 100% of your limit.",
            done = notifGranted,
            onClick = onAllowNotif
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                ShieldPrivacyIcon(
                    tint = MaterialTheme.colorScheme.primary,
                    contentDesc = "Privacy protection",
                    modifier = Modifier.padding(top = 2.dp),
                    size = 20.dp
                )
                Text(
                    text = "Your counts are local estimates based on swipe events in monitored apps. Dontscrol never reads your screen, captions, or messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PermRow(title: String, why: String, done: Boolean, onClick: () -> Unit) {
    val containerColor = if (done) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = why,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (done) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CheckBadgeIcon(
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            contentDesc = "$title granted",
                            size = 16.dp
                        )
                        Text(
                            text = "Granted",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            } else {
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
                ) {
                    Text("Allow")
                }
            }
        }
    }
}

@Composable
fun MainTabs() {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = {
                        HomeNavIcon(
                            tint = if (tab == 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            filled = tab == 0
                        )
                    },
                    label = { Text("Home") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = {
                        LimitsNavIcon(
                            tint = if (tab == 1) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            filled = tab == 1
                        )
                    },
                    label = { Text("Limits") },
                    colors = itemColors
                )
            }
        }
    ) { pad ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .consumeWindowInsets(pad)
        ) {
            if (tab == 0) Home() else Limits()
        }
    }
}

@Composable
fun Home() {
    val ctx = LocalContext.current
    val day = remember { LocalDate.now().toString() }
    val rows by AppDb.get(ctx).dao().observe(day).collectAsState(emptyList())
    val limit by ctx.limitFlow().collectAsState(40)
    val total = Apps.totalSwipes(rows)
    val byApp = Apps.swipesByLabel(rows)
    val formattedDate = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
    }
    HomeContent(
        dateLabel = formattedDate,
        total = total,
        limit = limit,
        byApp = byApp
    )
}

@Composable
private fun HomeContent(
    dateLabel: String,
    total: Int,
    limit: Int,
    byApp: Map<String, Int>
) {
    val safeLimit = limit.coerceAtLeast(1)
    val rawFrac = (total.toFloat() / safeLimit).coerceIn(0f, 1f)
    val animatedFrac by animateFloatAsState(
        targetValue = rawFrac,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "homeRingProgress"
    )
    val darkTheme = isSystemInDarkTheme()
    val accentColor by animateColorAsState(
        targetValue = usageAccentColor(rawFrac, darkTheme),
        animationSpec = tween(durationMillis = 500),
        label = "homeRingAccent"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val statusLine = if (total >= safeLimit) "Limit reached for today" else "${safeLimit - total} left today"
    val motivation = remember(total, safeLimit, rawFrac) {
        when {
            total == 0 -> "Nothing yet today, nice start."
            rawFrac < 0.50f -> "Calm pace. Plenty of breathing room left."
            rawFrac <= 0.80f -> "Over halfway there. Check in with how you feel."
            total < safeLimit -> "Close to your daily boundary. A good moment to pause."
            else -> "You've hit today's pause point. Step away for a bit."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Today",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .size(236.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "$total of $safeLimit videos swiped today. $statusLine."
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 18.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawCircle(
                    color = accentColor.copy(alpha = 0.06f),
                    radius = (size.minDimension - strokePx * 1.4f) / 2f
                )
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                if (animatedFrac > 0f) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFrac,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$total / $safeLimit",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "videos today",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = motivation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        AnimatedVisibility(
            visible = total == 0 && byApp.isEmpty(),
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200))
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Nothing yet today, nice start",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Your swipes in Instagram, TikTok, and YouTube will gently show up here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = byApp.isNotEmpty(),
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200))
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "By app",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    byApp.entries.sortedByDescending { it.value }.forEach { (name, count) ->
                        AppUsageRow(
                            name = name,
                            count = count,
                            limit = safeLimit,
                            accentColor = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    name: String,
    count: Int,
    limit: Int,
    accentColor: androidx.compose.ui.graphics.Color
) {
    val barFrac by animateFloatAsState(
        targetValue = (count.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "appBar_$name"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (count == 1) "1 video" else "$count videos",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { barFrac },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .semantics { contentDescription = "$name: $count of $limit videos" },
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
fun Limits() {
    val ctx = LocalContext.current
    val saved by ctx.limitFlow().collectAsState(40)
    var v by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    val scope = rememberCoroutineScope()
    LimitsContent(
        value = v,
        onValueChange = { v = it },
        onValueChangeFinished = { scope.launch { ctx.setLimit(v.toInt()) } },
        onSelectPreset = { preset ->
            v = preset.toFloat()
            scope.launch { ctx.setLimit(preset) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LimitsContent(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onSelectPreset: (Int) -> Unit
) {
    val roundedValue = value.toInt()
    val presets = listOf(20, 40, 60)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Daily limit",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Choose a comfortable boundary for short-form videos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$roundedValue",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "videos per day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = value,
                        onValueChange = onValueChange,
                        valueRange = 5f..200f,
                        onValueChangeFinished = onValueChangeFinished,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.semantics {
                            contentDescription = "Daily limit slider, $roundedValue videos"
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "5",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "200",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    presets.forEach { preset ->
                        val selected = roundedValue == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(preset) },
                            label = { Text("$preset videos") },
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "How counting works",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Counts increase by 1 on each vertical swipe in Instagram, TikTok, and YouTube. Everything stays on your device, warnings arrive at 50%, 80%, and 100%, and your count resets automatically at midnight.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Preview helpers (add androidx.compose.ui:ui-tooling-preview to annotate with @Preview)
@Composable
fun OnboardingPreview() {
    DontscrolTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            OnboardingContent(
                usageGranted = true,
                overlayGranted = true,
                accessibilityGranted = false,
                notifGranted = false,
                onAllowUsage = {},
                onAllowOverlay = {},
                onAllowAccessibility = {},
                onAllowNotif = {}
            )
        }
    }
}

@Composable
fun HomeEmptyPreview() {
    DontscrolTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeContent(
                dateLabel = "Sunday, Dec 13",
                total = 0,
                limit = 40,
                byApp = emptyMap()
            )
        }
    }
}

@Composable
fun HomeActivePreview() {
    DontscrolTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeContent(
                dateLabel = "Sunday, Dec 13",
                total = 26,
                limit = 40,
                byApp = mapOf("Instagram" to 14, "YouTube" to 8, "TikTok" to 4)
            )
        }
    }
}

@Composable
fun LimitsPreview() {
    DontscrolTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            LimitsContent(
                value = 40f,
                onValueChange = {},
                onValueChangeFinished = {},
                onSelectPreset = {}
            )
        }
    }
}
