package com.looper.base.widget.screentime

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Process
import androidx.core.graphics.drawable.toBitmap
import com.looper.base.base.storage.screenTimeGoalMinutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * Computes screen time from UsageStatsManager events. Needs "Usage access" (PACKAGE_USAGE_STATS),
 * granted by the user in Settings.
 *
 * Foreground time is summed from resume -> pause/stop events, like Digital Wellbeing does;
 * queryUsageStats() buckets are coarser and often disagree with it.
 */
object ScreenTimeMonitor {

    // UsageEvents.Event constants; ACTIVITY_RESUMED/PAUSED (API 29) share the values of the older
    // MOVE_TO_FOREGROUND/BACKGROUND, so the literals work from API 24.
    private const val EVENT_RESUMED = 1
    private const val EVENT_PAUSED = 2
    private const val EVENT_STOPPED = 23

    private const val ICON_SIZE_PX = 96
    private const val TOP_APPS = 3
    private const val DAYS = 7
    private const val STALE_AFTER_MS = 60_000L

    private val _state = MutableStateFlow(ScreenTimeState.NoAccess)
    val state: StateFlow<ScreenTimeState> = _state.asStateFlow()

    private val mutex = Mutex()

    /** Totals of finished days never change: compute them once. Key = local midnight. */
    private val pastDayTotals = ConcurrentHashMap<Long, Long>()
    private val icons = ConcurrentHashMap<String, Bitmap>()

    fun iconFor(packageName: String): Bitmap? = icons[packageName]

    // Both AppOps checks are deprecated on recent SDKs but remain the way to read this app op.
    @Suppress("DEPRECATION")
    fun hasAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    suspend fun refreshIfStale(context: Context) {
        if (System.currentTimeMillis() - _state.value.updatedAtMillis > STALE_AFTER_MS) refresh(context)
    }

    /** [goalMinutes]: a goal just picked, which may not be in AppDataStore yet; null = read the saved one. */
    suspend fun refresh(context: Context, goalMinutes: Int? = null): ScreenTimeState = withContext(Dispatchers.Default) {
        mutex.withLock {
            val appContext = context.applicationContext
            val goal = goalMinutes ?: screenTimeGoalMinutes.first()
            val newState = if (hasAccess(appContext)) {
                compute(appContext, goal)
            } else {
                ScreenTimeState.NoAccess.copy(goalMinutes = goal, updatedAtMillis = System.currentTimeMillis())
            }
            _state.value = newState
            newState
        }
    }

    private fun compute(context: Context, goalMinutes: Int): ScreenTimeState {
        val usageStats = context.getSystemService(UsageStatsManager::class.java)
        val excluded = excludedPackages(context)
        val now = System.currentTimeMillis()
        val todayStart = startOfDay(now, daysAgo = 0)

        val todayByApp = foregroundByPackage(usageStats, todayStart, now, excluded)
        val todayTotal = todayByApp.values.sum()

        pastDayTotals.keys.removeAll { it < startOfDay(now, daysAgo = DAYS) }
        val week = (DAYS - 1 downTo 1).map { daysAgo ->
            val start = startOfDay(now, daysAgo)
            val end = startOfDay(now, daysAgo - 1)
            val total = pastDayTotals.getOrPut(start) {
                foregroundByPackage(usageStats, start, end, excluded).values.sum()
            }
            DayUsage(dayStartMillis = start, millis = total, isToday = false)
        } + DayUsage(dayStartMillis = todayStart, millis = todayTotal, isToday = true)

        val topApps = todayByApp.entries
            .sortedByDescending { it.value }
            .take(TOP_APPS)
            .map { (packageName, millis) ->
                cacheIcon(context, packageName)
                AppUsage(packageName = packageName, label = appLabel(context, packageName), millis = millis)
            }

        return ScreenTimeState(
            hasAccess = true,
            todayMillis = todayTotal,
            goalMinutes = goalMinutes,
            topApps = topApps,
            week = week,
            updatedAtMillis = now,
        )
    }

    /** Foreground time per package in [start, end). */
    private fun foregroundByPackage(
        usageStats: UsageStatsManager,
        start: Long,
        end: Long,
        excluded: Set<String>,
    ): Map<String, Long> {
        val events = usageStats.queryEvents(start, end)
        val event = UsageEvents.Event()
        val resumedAt = HashMap<String, Long>()
        val seen = HashSet<String>()
        val totals = HashMap<String, Long>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val packageName = event.packageName ?: continue
            when (event.eventType) {
                EVENT_RESUMED -> {
                    seen += packageName
                    resumedAt.putIfAbsent(packageName, event.timeStamp)
                }
                EVENT_PAUSED, EVENT_STOPPED -> {
                    val from = resumedAt.remove(packageName)
                        // Already in the foreground when the range started (e.g. across midnight).
                        ?: if (packageName !in seen) start else null
                    seen += packageName
                    if (from != null) totals.merge(packageName, event.timeStamp - from, Long::plus)
                }
            }
        }
        // Still in the foreground at the end of the range.
        resumedAt.forEach { (packageName, from) -> totals.merge(packageName, end - from, Long::plus) }

        return totals.filterKeys { it !in excluded }.filterValues { it > 0 }
    }

    /** Launchers and System UI don't count as "using an app", same as Digital Wellbeing. */
    private fun excludedPackages(context: Context): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = context.packageManager.queryIntentActivities(home, 0)
            .mapNotNull { it.activityInfo?.packageName }
        return (launchers + "com.android.systemui").toSet()
    }

    private fun appLabel(context: Context, packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    private fun cacheIcon(context: Context, packageName: String) {
        if (icons.containsKey(packageName)) return
        try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            // Small, so several icons stay far below the widget bitmap memory cap.
            icons[packageName] = drawable.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        } catch (_: PackageManager.NameNotFoundException) {
            // No icon: the widget shows the name only.
        }
    }

    private fun startOfDay(nowMillis: Long, daysAgo: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
