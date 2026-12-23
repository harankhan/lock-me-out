package com.lockmeout.web;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BlockerService extends Service {
    public static final String ACTION_START = "com.lockmeout.web.action.START";
    public static final String ACTION_STOP = "com.lockmeout.web.action.STOP";
    private static final String CHANNEL = "lockmeout_monitor";

    private Handler handler;
    private Runnable tick;
    private boolean overlayShown = false;
    private String currentTarget = null;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(1, buildNotification());
        if (handler == null) {
            handler = new Handler(Looper.getMainLooper());
            tick = new Runnable() { public void run() { check(); } };
            handler.postDelayed(tick, 500);
        }
        return START_STICKY;
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Lock Me Out Monitor", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
        return new Notification.Builder(this, CHANNEL)
                .setContentTitle("Lock Me Out")
                .setContentText("Protecting your focus")
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .build();
    }

    private void check() {
        String self = getPackageName();
        Set<String> blocked = computeBlockedPackages(this);

        if (blocked.isEmpty()) {
            if (overlayShown) dismissOverlay();
            overlayShown = false;
            currentTarget = null;
            handler.postDelayed(tick, 1000);
            return;
        }

        String fg = getForegroundPackage(this);
        // Ignore our own package (the overlay activity is foreground while shown)
        // and unknown states — keep the current overlay state unchanged.
        if (fg == null || fg.equals(self)) {
            handler.postDelayed(tick, 500);
            return;
        }

        if (blocked.contains(fg)) {
            if (!overlayShown || !fg.equals(currentTarget)) {
                showOverlay(this, fg);
                currentTarget = fg;
                overlayShown = true;
                bounceHome();
            }
        } else {
            if (overlayShown) {
                dismissOverlay();
                overlayShown = false;
                currentTarget = null;
            }
        }
        handler.postDelayed(tick, 500);
    }

    private void showOverlay(Context ctx, String pkg) {
        Intent i = new Intent(ctx, LockOverlayActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("app", labelFor(ctx, pkg));
        ctx.startActivity(i);
    }

    private void dismissOverlay() {
        Intent i = new Intent(this, LockOverlayActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.setAction(LockOverlayActivity.ACTION_DISMISS);
        startActivity(i);
    }

    // Send the user to the home screen so the blocked app does not actually open.
    private void bounceHome() {
        Intent h = new Intent(Intent.ACTION_MAIN);
        h.addCategory(Intent.CATEGORY_HOME);
        h.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(h);
    }

    static Set<String> computeBlockedPackages(Context ctx) {
        Set<String> out = new HashSet<>();
        SharedPreferences sp = ctx.getSharedPreferences(AppBlockerPlugin.PREFS, Context.MODE_PRIVATE);
        String json = sp.getString(AppBlockerPlugin.KEY_CONFIGS, "[]");
        try {
            JSONArray arr = new JSONArray(json);
            Calendar cal = Calendar.getInstance();
            int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
            int wd = cal.get(Calendar.DAY_OF_WEEK); // 1=Sun..7=Sat
            String today = ymd(cal);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject c = arr.getJSONObject(i);
                boolean active;
                if ("manual".equals(c.optString("mode"))) {
                    active = c.optString("createdDate", "").equals(today) && nowMin < c.optInt("endMin");
                } else {
                    JSONArray days = c.optJSONArray("days");
                    boolean dayMatch = false;
                    if (days != null) {
                        for (int j = 0; j < days.length(); j++) {
                            if (days.getInt(j) == wd) { dayMatch = true; break; }
                        }
                    }
                    active = dayMatch && c.optInt("startMin") <= nowMin && nowMin < c.optInt("endMin");
                }
                if (active) {
                    JSONArray apps = c.optJSONArray("apps");
                    if (apps != null) for (int k = 0; k < apps.length(); k++) out.add(apps.getString(k));
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    static long remainingMs(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(AppBlockerPlugin.PREFS, Context.MODE_PRIVATE);
        String json = sp.getString(AppBlockerPlugin.KEY_CONFIGS, "[]");
        long minRemain = Long.MAX_VALUE;
        try {
            JSONArray arr = new JSONArray(json);
            Calendar cal = Calendar.getInstance();
            int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
            int sec = cal.get(Calendar.SECOND);
            int wd = cal.get(Calendar.DAY_OF_WEEK);
            String today = ymd(cal);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject c = arr.getJSONObject(i);
                int endMin = c.optInt("endMin");
                boolean active;
                if ("manual".equals(c.optString("mode"))) {
                    active = c.optString("createdDate", "").equals(today) && nowMin < endMin;
                } else {
                    JSONArray days = c.optJSONArray("days");
                    boolean dayMatch = false;
                    if (days != null) {
                        for (int j = 0; j < days.length(); j++) {
                            if (days.getInt(j) == wd) { dayMatch = true; break; }
                        }
                    }
                    active = dayMatch && c.optInt("startMin") <= nowMin && nowMin < endMin;
                }
                if (active) {
                    long rem = (endMin - nowMin) * 60000L - sec * 1000L;
                    if (rem < minRemain) minRemain = rem;
                }
            }
        } catch (Exception ignored) {}
        return minRemain == Long.MAX_VALUE ? 0 : minRemain;
    }

    static String getForegroundPackage(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return null;
        UsageStatsManager usm = (UsageStatsManager) ctx.getSystemService(USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 5000, now);
        String top = null;
        long last = 0;
        for (UsageStats s : stats) {
            if (s.getLastTimeUsed() > last) { last = s.getLastTimeUsed(); top = s.getPackageName(); }
        }
        return top;
    }

    static String labelFor(Context ctx, String pkg) {
        try {
            return ctx.getPackageManager().getApplicationLabel(ctx.getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) { return pkg; }
    }

    static String ymd(Calendar c) {
        return c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH);
    }

    @Override
    public void onDestroy() {
        if (handler != null) handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
