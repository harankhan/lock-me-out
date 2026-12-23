package com.lockmeout.app.utils

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable
)

object PackageUtils {

    fun getInstalledApps(ctx: Context): List<AppInfo> {
        val pm = ctx.packageManager
        val main = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = pm.queryIntentActivities(main, 0)
        val seen = mutableSetOf<String>()
        val out = mutableListOf<AppInfo>()
        for (ri in resolved) {
            val pkg = ri.activityInfo.packageName
            if (pkg == "com.lockmeout.app" || !seen.add(pkg)) continue
            val ai: ApplicationInfo? = try { pm.getApplicationInfo(pkg, 0) } catch (_: Exception) { null }
            if (ai != null && (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
                // skip most system apps (but keep a few common ones)
                val keep = pkg.startsWith("com.google") || pkg.startsWith("com.android.chrome")
                if (!keep) continue
            }
            out.add(AppInfo(pkg, ri.loadLabel(pm).toString(), ri.loadIcon(pm)))
        }
        out.sortBy { it.label.lowercase() }
        return out
    }

    fun getAppIcon(ctx: Context, pkg: String): Drawable? = try {
        ctx.packageManager.getApplicationIcon(pkg)
    } catch (_: Exception) { null }

    fun getAppLabel(ctx: Context, pkg: String): String = try {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) { pkg }
}
