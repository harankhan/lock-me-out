package com.lockmeout.web;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import java.util.Locale;

public class LockOverlayActivity extends Activity {
    public static final String ACTION_DISMISS = "com.lockmeout.web.action.DISMISS";
    private TextView appView;
    private TextView timeView;
    private Handler handler;
    private Runnable tick;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_lock_overlay);
        appView = findViewById(R.id.overlay_app);
        timeView = findViewById(R.id.overlay_time);
        Button back = findViewById(R.id.overlay_back);
        back.setOnClickListener(v -> goHome());
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        if (ACTION_DISMISS.equals(intent.getAction())) {
            finish();
            return;
        }
        String app = intent.getStringExtra("app");
        if (app != null && appView != null) appView.setText(app);
        if (handler == null) {
            handler = new Handler(Looper.getMainLooper());
            tick = new Runnable() { public void run() { updateTime(); handler.postDelayed(tick, 1000); } };
            updateTime();
            handler.postDelayed(tick, 1000);
        }
    }

    private void updateTime() {
        if (timeView != null) timeView.setText(fmt(BlockerService.remainingMs(this)));
    }

    private String fmt(long ms) {
        ms = Math.max(0, ms);
        long s = ms / 1000;
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, sec);
        return String.format(Locale.US, "%02d:%02d", m, sec);
    }

    private void goHome() {
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_HOME);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    @Override
    public void onBackPressed() { goHome(); }

    @Override
    protected void onDestroy() {
        if (handler != null) handler.removeCallbacks(tick);
        super.onDestroy();
    }
}
