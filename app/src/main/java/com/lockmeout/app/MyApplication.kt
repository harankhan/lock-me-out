package com.lockmeout.app

import android.app.Application
import android.content.Intent
import java.io.PrintWriter
import java.io.StringWriter

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val log = sw.toString()
                openFileOutput("crash.txt", MODE_PRIVATE).write(log.toByteArray())
                val intent = Intent(this, CrashActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                startActivity(intent)
            } catch (_: Exception) {
                // fall through to default handler
                previous?.uncaughtException(thread, throwable)
            }
        }
    }
}
