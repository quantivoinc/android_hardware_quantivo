package com.quantivoinc.kiosk;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.util.Log;
import android.view.Display;

import java.util.Arrays;

/**
 * Makes the built-in display run at its highest resolution by default.
 */
final class DefaultResolution {
    private static final String TAG = "KioskResolution";
    private static final String PREFS = "default_resolution";
    private static final String KEY_APPLIED = "applied";

    private DefaultResolution() {}

    static void apply(Context context) {
        try {
            SharedPreferences prefs = context.createDeviceProtectedStorageContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (prefs.getBoolean(KEY_APPLIED, false)) {
                return;
            }
            Display display = context.getSystemService(DisplayManager.class)
                    .getDisplay(Display.DEFAULT_DISPLAY);
            if (display == null) {
                return;
            }
            Display.Mode current = display.getMode();
            Display.Mode best = null;
            for (Display.Mode mode : display.getSupportedModes()) {
                if (best == null || pixels(mode) > pixels(best)
                        || (pixels(mode) == pixels(best)
                                && closer(mode, best, current.getRefreshRate()))) {
                    best = mode;
                }
            }
            if (best == null) {
                return;
            }
            display.setUserPreferredDisplayMode(best);

            Display.Mode stored = display.getUserPreferredDisplayMode();
            if (stored != null && pixels(stored) == pixels(best)) {
                prefs.edit().putBoolean(KEY_APPLIED, true).apply();
            }
        } catch (Throwable t) {
            // Never let this stop the rest of Application.onCreate.
            Log.e(TAG, "could not set default resolution", t);
        }
    }

    private static long pixels(Display.Mode m) {
        return (long) m.getPhysicalWidth() * m.getPhysicalHeight();
    }

    /** Among modes with the same size, prefer the one closest to the current refresh rate. */
    private static boolean closer(Display.Mode a, Display.Mode b, float rate) {
        return Math.abs(a.getRefreshRate() - rate) < Math.abs(b.getRefreshRate() - rate);
    }
}
