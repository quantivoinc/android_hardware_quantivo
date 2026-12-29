package com.quantivoinc.kiosk;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/**
 * Kiosk host: a blank black screen (see KioskTheme) that launches the target app.
 * System-level locking (status bar, nav bar, keys) is enforced by the ROM
 * when ro.quantivo.kiosk=1; this activity only keeps itself immersive.
 */
public class KioskActivity extends Activity {
    private static final String TAG = "QuantivoKiosk";
    private static final String TARGET_PACKAGE = "com.urubah.binacular";
    private static final String TARGET_ACTIVITY = "com.unity3d.player.UnityPlayerGameActivity";
    private static final long FIRST_DELAY_MS = 300;
    // Retry interval; also acts as a back-off when the app keeps crashing.
    private static final long RETRY_DELAY_MS = 2000;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mLaunchTarget = new Runnable() {
        @Override
        public void run() {
            launchTarget();
            // Still resumed means the target did not come to the front (not unlocked yet,
            // crashed, or not installed): try again.
            mHandler.postDelayed(this, RETRY_DELAY_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();

        mHandler.removeCallbacks(mLaunchTarget);

        if (isTargetPackageInstalled()) {
            mHandler.postDelayed(mLaunchTarget, FIRST_DELAY_MS);
        } else {
            Log.i(TAG, TARGET_PACKAGE + " is not installed. Staying in kiosk.");
        }
    }

    @Override
    protected void onPause() {
        mHandler.removeCallbacks(mLaunchTarget);
        super.onPause();
    }

    private void launchTarget() {
        if (!isTargetPackageInstalled()) {
            Log.w(TAG, TARGET_PACKAGE + " is not installed.");
            mHandler.removeCallbacks(mLaunchTarget);
            return;
        }

        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.setClassName(TARGET_PACKAGE, TARGET_ACTIVITY);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        } catch (RuntimeException e) {
            Log.w(TAG, "Cannot start " + TARGET_PACKAGE + ": " + e);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    private void hideSystemBars() {
        WindowInsetsController c = getWindow().getInsetsController();
        if (c != null) {
            c.hide(WindowInsets.Type.systemBars());
            c.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    @Override
    public void onBackPressed() {
        // Swallow back.
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        return keyCode == KeyEvent.KEYCODE_BACK || super.onKeyDown(keyCode, event);
    }

    private boolean isTargetPackageInstalled() {
        try {
            getPackageManager().getPackageInfo(TARGET_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
    }
}
}
