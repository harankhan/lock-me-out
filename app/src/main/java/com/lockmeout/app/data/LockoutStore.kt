package com.lockmeout.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object LockoutStore {

    private const val PREFS = "lockmeout_prefs"
    private const val KEY_LIST = "lockout_list"
    private const val KEY_REGULAR_ON = "regular_enabled"
    private const val KEY_USAGE_ON = "usage_enabled"
    private const val KEY_PASSWORD = "password"
    private const val KEY_SUSPEND = "suspend_map"            // lockoutId -> untilMs
    private const val KEY_GLOBAL_SUSPEND = "global_suspend_until"
    private const val KEY_EMERGENCY_ON = "emergency_enabled"
    private const val KEY_EMERGENCY_DUR = "emergency_duration"
    private const val KEY_EMERGENCY_WAIT = "emergency_wait"
    private const val KEY_LAST_EMERGENCY = "last_emergency"
    private const val KEY_MONITOR_ON = "monitor_on"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadAll(ctx: Context): MutableList<Lockout> {
        val arr = JSONArray(sp(ctx).getString(KEY_LIST, "[]") ?: "[]")
        val out = mutableListOf<Lockout>()
        for (i in 0 until arr.length()) {
            try { out.add(Lockout.fromJson(arr.getJSONObject(i))) } catch (_: Exception) {}
        }
        return out
    }

    fun saveAll(ctx: Context, list: List<Lockout>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp(ctx).edit().putString(KEY_LIST, arr.toString()).apply()
    }

    fun upsert(ctx: Context, l: Lockout) {
        val list = loadAll(ctx)
        val idx = list.indexOfFirst { it.id == l.id }
        if (idx >= 0) list[idx] = l else list.add(l)
        saveAll(ctx, list)
    }

    fun delete(ctx: Context, id: String) {
        saveAll(ctx, loadAll(ctx).filter { it.id != id })
    }

    fun get(ctx: Context, id: String): Lockout? = loadAll(ctx).firstOrNull { it.id == id }

    fun regularEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_REGULAR_ON, true)
    fun setRegularEnabled(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_REGULAR_ON, v).apply()
    fun usageEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_USAGE_ON, true)
    fun setUsageEnabled(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_USAGE_ON, v).apply()

    fun password(ctx: Context): String? {
        val p = sp(ctx).getString(KEY_PASSWORD, null)
        return if (p.isNullOrEmpty()) null else p
    }
    fun setPassword(ctx: Context, p: String?) = sp(ctx).edit().putString(KEY_PASSWORD, p).apply()

    // Per-lockout suspend (break / paid exit / emergency)
    private fun suspendMap(ctx: Context): JSONObject {
        return try { JSONObject(sp(ctx).getString(KEY_SUSPEND, "{}") ?: "{}") } catch (_: Exception) { JSONObject() }
    }
    fun suspendUntil(ctx: Context, id: String): Long {
        return suspendMap(ctx).optLong(id, 0L)
    }
    fun setSuspendUntil(ctx: Context, id: String, untilMs: Long) {
        val m = suspendMap(ctx)
        if (untilMs <= 0) m.remove(id) else m.put(id, untilMs)
        sp(ctx).edit().putString(KEY_SUSPEND, m.toString()).apply()
    }
    fun clearSuspend(ctx: Context, id: String) = setSuspendUntil(ctx, id, 0L)

    fun globalSuspendUntil(ctx: Context) = sp(ctx).getLong(KEY_GLOBAL_SUSPEND, 0L)
    fun setGlobalSuspendUntil(ctx: Context, untilMs: Long) = sp(ctx).edit().putLong(KEY_GLOBAL_SUSPEND, untilMs).apply()

    fun emergencyEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_EMERGENCY_ON, false)
    fun setEmergencyEnabled(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_EMERGENCY_ON, v).apply()
    fun emergencyDurationMin(ctx: Context) = sp(ctx).getInt(KEY_EMERGENCY_DUR, 5)
    fun setEmergencyDurationMin(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_EMERGENCY_DUR, v).apply()
    fun emergencyWaitMin(ctx: Context) = sp(ctx).getInt(KEY_EMERGENCY_WAIT, 30)
    fun setEmergencyWaitMin(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_EMERGENCY_WAIT, v).apply()
    fun lastEmergencyMs(ctx: Context) = sp(ctx).getLong(KEY_LAST_EMERGENCY, 0L)
    fun setLastEmergencyMs(ctx: Context, v: Long) = sp(ctx).edit().putLong(KEY_LAST_EMERGENCY, v).apply()

    fun monitorOn(ctx: Context) = sp(ctx).getBoolean(KEY_MONITOR_ON, false)
    fun setMonitorOn(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_MONITOR_ON, v).apply()
}
