package com.quantivoinc.arwifipvn;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "ArWifiProvisioner";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null ||
                !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        Log.i(TAG, "Android boot completed");

        final PendingResult pendingResult = goAsync();

        new Thread(() -> {
            try {
                WifiProvisioner provisioner =
                        new WifiProvisioner(context);

                provisioner.provision();

            } catch (Exception e) {
                Log.e(TAG, "Wi-Fi provisioning failed", e);

            } finally {
                pendingResult.finish();
            }

        }, "ArWifiProvisioner").start();
    }
}
