package com.quantivoinc.kiosk;

import android.app.Application;

public class KioskApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        DefaultResolution.apply(this);
        new IpReporter(this).start();
    }
}
