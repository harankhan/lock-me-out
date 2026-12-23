package com.lockmeout.app.utils

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.location.LocationManager
import com.lockmeout.app.data.Lockout
import com.lockmeout.app.data.LockoutStore
import java.util.Calendar
import kotlin.math.abs

object LockoutEngine {

    /** Packages that must never be blocked. */
    private val EXEMPT = setOf(
        "com.lockmeout.app",
        "android",
        "com.android.systemui",
        "com.android.launcher3",
        "com.sec.android.app.launcher",
        "com.google.android.permissioncontroller"
    )

    fun isExempt(pkg: String?): Boolean = pkg == null || pkg.isEmpty() || EXEMPT.contains(pkg)

    fun now(): Calendar = Calendar.getInstance()

    fun withinSchedule(l: Lockout, now: Calendar): Boolean {
        if (l.repeat) {
            val dow = now.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
            if (dow !in l.days.indices || !l.days[dow]) return false
            val min = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            return if (l.startMin <= l.endMin) min in l.startMin until l.endMin
            else min >= l.startMin || min < l.endMin
        } else {
            val t = now.timeInMillis
            return t in l.oneStart until l.oneEnd
        }
    }

    fun isSuspended(ctx: Context, l: Lockout, now: Calendar): Boolean {
        val t = now.timeInMillis
        if (LockoutStore.suspendUntil(ctx, l.id) > t) return true
        if (LockoutStore.globalSuspendUntil(ctx) > t) return true
        return false
    }

    /** Synchronous best-effort location check. */
    private fun atAllowedLocation(ctx: Context, l: Lockout): Boolean {
        if (l.locations.isEmpty()) return true
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return true
        val best = listOf(
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER),
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER),
            lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        ).filterNotNull().maxByOrNull { it.time } ?: return true
        for (loc in l.locations) {
            val d = FloatArray(1)
            android.location.Location.distanceBetween(
                best.latitude, best.longitude, loc.lat, loc.lng, d)
            val inside = d[0] <= loc.radius
            if (l.locationMode == Lockout.LOC_ALLOW && inside) return true
            if (l.locationMode == Lockout.LOC_BLOCK && inside) return false
        }
        // not inside any listed location
        return l.locationMode == Lockout.LOC_BLOCK
    }

    fun isActiveNow(ctx: Context, l: Lockout, now: Calendar = now()): Boolean {
        if (!l.enabled) return false
        if (isSuspended(ctx, l, now)) return false
        if (!withinSchedule(l, now)) {
            // usage-based lockouts that have already tripped stay active until their window resets
            if (l.type == Lockout.TYPE_USAGE && usageTripped(ctx, l, now)) return true
            return false
        }
        if (l.locationSpecific) {
            if (!atAllowedLocation(ctx, l)) return false
        }
        if (l.type == Lockout.TYPE_USAGE && !usageTripped(ctx, l, now)) return false
        return true
    }

    /** For matching a usage lockout's limit. */
    private fun usageTripped(ctx: Context, l: Lockout, now: Calendar): Boolean {
        if (l.usageRuleType == Lockout.USAGE_NONE) return true
        val s = usageSinceMidnight(ctx, now)
        return when (l.usageRuleType) {
            Lockout.USAGE_SCREEN_APP -> s.appTimeMs >= l.usageLimitMin * 60_000L
            Lockout.USAGE_SCREEN_TOTAL -> s.totalTimeMs >= l.usageLimitMin * 60_000L
            Lockout.USAGE_LAUNCHES -> s.launchCount >= l.usageLimitCount
            Lockout.USAGE_UNLOCKS -> s.unlockCount >= l.usageLimitCount
            else -> false
        }
    }

    data class UsageSummary(
        var totalTimeMs: Long = 0,
        var appTimeMs: Long = 0,
        var launchCount: Int = 0,
        var unlockCount: Int = 0,
        var unlockedBuckets: MutableSet<Long> = mutableSetOf()
    )

    private val resumeTimes = mutableMapOf<String, Long>()

    fun usageSinceMidnight(ctx: Context, now: Calendar = now()): UsageSummary {
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return UsageSummary()
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = now.timeInMillis
        val events = usm.queryEvents(start, end) ?: return UsageSummary()
        val summary = UsageSummary()
        val launched = mutableSetOf<String>()
        resumeTimes.clear()
        while (events.hasNextEvent()) {
            val e = UsageEvents.Event()
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (e.packageName != null) resumeTimes[e.packageName] = e.timeStamp
                    if (e.packageName != null && e.packageName != "com.lockmeout.app") launched.add(e.packageName)
                }
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    val begin = resumeTimes[e.packageName] ?: e.timeStamp
                    val delta = maxOf(0L, e.timeStamp - begin)
                    summary.totalTimeMs += delta
                    if (e.packageName != "com.lockmeout.app") summary.appTimeMs += delta
                }
                UsageEvents.Event.USER_INTERACTION -> {
                    val bucket = e.timeStamp / 60_000
                    if (!summary.unlockedBuckets.contains(bucket)) {
                        summary.unlockedBuckets.add(bucket)
                        summary.unlockCount++
                    }
                }
            }
        }
        summary.launchCount = launched.size
        return summary
    }

    /** Would this lockout block the given package right now? */
    fun shouldBlock(ctx: Context, l: Lockout, pkg: String, now: Calendar = now()): Boolean {
        if (isExempt(pkg)) return false
        if (!isActiveNow(ctx, l, now)) return false
        return when (l.mode) {
            Lockout.MODE_BLOCK -> l.apps.contains(pkg)
            Lockout.MODE_ALLOW -> !l.apps.contains(pkg)
            Lockout.MODE_LOCKSCREEN -> true
            else -> false
        }
    }

    /** All currently-active lockouts blocking this package. */
    fun activeBlockers(ctx: Context, pkg: String, now: Calendar = now()): List<Lockout> {
        if (isExempt(pkg)) return emptyList()
        return LockoutStore.loadAll(ctx).filter { shouldBlock(ctx, it, pkg, now) }
    }

    fun formatMin(min: Int): String {
        val h = min / 60
        val m = min % 60
        val am = if (h < 12) "AM" else "PM"
        var hh = if (h % 12 == 0) 12 else h % 12
        return "%d:%02d %s".format(hh, m, am)
    }

    fun formatTimeRange(l: Lockout): String = if (l.repeat) "${formatMin(l.startMin)} - ${formatMin(l.endMin)}" else "One-time"

    fun timeRemainingMs(l: Lockout, now: Calendar = now()): Long {
        val end = if (l.repeat) {
            val cal = now.clone() as Calendar
            var endMin = l.endMin
            if (l.startMin > l.endMin && now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) < l.endMin) {
                // wrapped, end is today before midnight
            }
            val cur = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val target = if (cur < l.endMin) l.endMin else l.endMin + 1440
            cal.apply { add(Calendar.MINUTE, target - cur) }.timeInMillis
        } else {
            l.oneEnd
        }
        return maxOf(0, end - now.timeInMillis)
    }

    fun formatDuration(ms: Long): String {
        val totalMin = (ms / 60000).toInt()
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "%dh %dm" else "%dm".format(m)
    }

    /** Earliest future time a lockout starts or ends (for scheduling alarms). */
    fun nextTransition(ctx: Context, now: Calendar = now()): Long? {
        var next: Long? = null
        for (l in LockoutStore.loadAll(ctx)) {
            if (!l.enabled) continue
            val t = if (isActiveNow(ctx, l, now)) {
                if (l.repeat) {
                    val cal = now.clone() as Calendar
                    val cur = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                    val target = if (cur < l.endMin) l.endMin else l.endMin + 1440
                    cal.apply { add(Calendar.MINUTE, target - cur) }.timeInMillis
                } else l.oneEnd
            } else {
                if (l.repeat) {
                    val cal = now.clone() as Calendar
                    var start: Long? = null
                    for (dayOffset in 0 until 8) {
                        val dow = (cal.get(Calendar.DAY_OF_WEEK) - 1 + dayOffset) % 7
                        if (l.days.getOrElse(dow) { false }) {
                            val c2 = cal.clone() as Calendar
                            c2.add(Calendar.DATE, dayOffset)
                            c2.set(Calendar.HOUR_OF_DAY, l.startMin / 60)
                            c2.set(Calendar.MINUTE, l.startMin % 60)
                            c2.set(Calendar.SECOND, 0); c2.set(Calendar.MILLISECOND, 0)
                            if (c2.timeInMillis > now.timeInMillis) { start = c2.timeInMillis; break }
                        }
                    }
                    start
                } else if (l.oneStart > now.timeInMillis) l.oneStart else null
            }
            if (t != null && (next == null || t < next)) next = t
        }
        return next
    }
}
