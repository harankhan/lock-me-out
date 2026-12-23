package com.lockmeout.app.data

import org.json.JSONArray
import org.json.JSONObject

/** A single lockout rule, mirroring the TEQTIC scheduling model. */
data class Lockout(
    var id: String = java.util.UUID.randomUUID().toString(),
    var name: String = "Lockout",
    var enabled: Boolean = true,
    var type: Int = TYPE_REGULAR,            // 0 regular, 1 usage-based

    // schedule
    var repeat: Boolean = true,
    var days: BooleanArray = BooleanArray(7) { true }, // index 0=Sun .. 6=Sat
    var startMin: Int = 9 * 60,              // minutes from midnight
    var endMin: Int = 17 * 60,
    var oneStart: Long = 0,                  // epoch ms
    var oneEnd: Long = 0,

    // usage rule
    var usageRuleType: Int = USAGE_NONE,     // see USAGE_* constants
    var usageLimitMin: Int = 60,
    var usageLimitCount: Int = 20,
    var lockDurationMin: Int = 30,

    // blocking
    var mode: Int = MODE_BLOCK,              // 0 block, 1 allow, 2 lockscreen
    var apps: MutableSet<String> = mutableSetOf(),
    var urls: MutableSet<String> = mutableSetOf(),
    var websiteMode: Int = WEBSITE_BLOCK,    // 0 block, 1 allow

    // options
    var breaks: Boolean = false,
    var breakType: Int = BREAK_MANUAL,       // 0 manual,1 auto,2 autoClock
    var breakMin: Int = 5,
    var paidExit: Boolean = false,
    var locationSpecific: Boolean = false,
    var locationMode: Int = LOC_BLOCK,       // 0 block at loc, 1 allow at loc
    var locations: MutableList<Location> = mutableListOf(),
    var hideNotifications: Boolean = false,
    var pauseAudio: Boolean = false,
    var dnd: Boolean = false,
    var silentRinger: Boolean = false,
    var blockDns: Boolean = false
) {
    companion object {
        const val TYPE_REGULAR = 0
        const val TYPE_USAGE = 1

        const val USAGE_NONE = 0
        const val USAGE_SCREEN_APP = 1
        const val USAGE_SCREEN_TOTAL = 2
        const val USAGE_LAUNCHES = 3
        const val USAGE_UNLOCKS = 4

        const val MODE_BLOCK = 0
        const val MODE_ALLOW = 1
        const val MODE_LOCKSCREEN = 2

        const val WEBSITE_BLOCK = 0
        const val WEBSITE_ALLOW = 1

        const val BREAK_MANUAL = 0
        const val BREAK_AUTO = 1
        const val BREAK_AUTO_CLOCK = 2

        const val LOC_BLOCK = 0
        const val LOC_ALLOW = 1

        fun fromJson(o: JSONObject): Lockout {
            val l = Lockout()
            l.id = o.optString("id", l.id)
            l.name = o.optString("name", "Lockout")
            l.enabled = o.optBoolean("enabled", true)
            l.type = o.optInt("type", TYPE_REGULAR)
            l.repeat = o.optBoolean("repeat", true)
            val d = o.optJSONArray("days")
            if (d != null) for (i in 0 until minOf(7, d.length())) l.days[i] = d.getBoolean(i)
            l.startMin = o.optInt("startMin", 9 * 60)
            l.endMin = o.optInt("endMin", 17 * 60)
            l.oneStart = o.optLong("oneStart", 0)
            l.oneEnd = o.optLong("oneEnd", 0)
            l.usageRuleType = o.optInt("usageRuleType", USAGE_NONE)
            l.usageLimitMin = o.optInt("usageLimitMin", 60)
            l.usageLimitCount = o.optInt("usageLimitCount", 20)
            l.lockDurationMin = o.optInt("lockDurationMin", 30)
            l.mode = o.optInt("mode", MODE_BLOCK)
            l.apps = jsonSet(o.optJSONArray("apps"))
            l.urls = jsonSet(o.optJSONArray("urls"))
            l.websiteMode = o.optInt("websiteMode", WEBSITE_BLOCK)
            l.breaks = o.optBoolean("breaks", false)
            l.breakType = o.optInt("breakType", BREAK_MANUAL)
            l.breakMin = o.optInt("breakMin", 5)
            l.paidExit = o.optBoolean("paidExit", false)
            l.locationSpecific = o.optBoolean("locationSpecific", false)
            l.locationMode = o.optInt("locationMode", LOC_BLOCK)
            val loc = o.optJSONArray("locations")
            if (loc != null) for (i in 0 until loc.length()) {
                val jo = loc.getJSONObject(i)
                l.locations.add(Location(jo.optString("name"), jo.optDouble("lat"), jo.optDouble("lng"), jo.optInt("radius", 100)))
            }
            l.hideNotifications = o.optBoolean("hideNotifications", false)
            l.pauseAudio = o.optBoolean("pauseAudio", false)
            l.dnd = o.optBoolean("dnd", false)
            l.silentRinger = o.optBoolean("silentRinger", false)
            l.blockDns = o.optBoolean("blockDns", false)
            return l
        }

        private fun jsonSet(a: JSONArray?): MutableSet<String> {
            val s = mutableSetOf<String>()
            if (a != null) for (i in 0 until a.length()) s.add(a.getString(i))
            return s
        }
    }

    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("name", name)
        o.put("enabled", enabled)
        o.put("type", type)
        o.put("repeat", repeat)
        val d = JSONArray()
        for (b in days) d.put(b)
        o.put("days", d)
        o.put("startMin", startMin)
        o.put("endMin", endMin)
        o.put("oneStart", oneStart)
        o.put("oneEnd", oneEnd)
        o.put("usageRuleType", usageRuleType)
        o.put("usageLimitMin", usageLimitMin)
        o.put("usageLimitCount", usageLimitCount)
        o.put("lockDurationMin", lockDurationMin)
        o.put("mode", mode)
        o.put("apps", JSONArray(apps.toList()))
        o.put("urls", JSONArray(urls.toList()))
        o.put("websiteMode", websiteMode)
        o.put("breaks", breaks)
        o.put("breakType", breakType)
        o.put("breakMin", breakMin)
        o.put("paidExit", paidExit)
        o.put("locationSpecific", locationSpecific)
        o.put("locationMode", locationMode)
        val loc = JSONArray()
        for (p in locations) {
            val jo = JSONObject()
            jo.put("name", p.name); jo.put("lat", p.lat); jo.put("lng", p.lng); jo.put("radius", p.radius)
            loc.put(jo)
        }
        o.put("locations", loc)
        o.put("hideNotifications", hideNotifications)
        o.put("pauseAudio", pauseAudio)
        o.put("dnd", dnd)
        o.put("silentRinger", silentRinger)
        o.put("blockDns", blockDns)
        return o
    }
}

data class Location(var name: String, var lat: Double, var lng: Double, var radius: Int)
