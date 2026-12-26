package com.quantivoinc.arwifipvn;

import android.content.Context;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.os.SystemProperties;
import android.util.Log;

public class WifiProvisioner {

    private static final String TAG = "ArWifiProvisioner";

    private static final String PROP_ENABLED =
            "persist.vendor.ar.wifi.enabled";

    private static final String PROP_SSID =
            "persist.vendor.ar.wifi.ssid";

    private static final String PROP_PASSWORD =
            "persist.vendor.ar.wifi.password";

    private static final String PROP_SECURITY =
            "persist.vendor.ar.wifi.security";

    private final Context mContext;
    private final WifiManager mWifiManager;

    public WifiProvisioner(Context context) {

        mContext = context.getApplicationContext();

        mWifiManager = (WifiManager)
                mContext.getSystemService(Context.WIFI_SERVICE);
    }

    public void provision() {

        Log.i(TAG, "Starting Wi-Fi provisioning");

        // 1. Check configuration enable flag
        boolean enabled = SystemProperties.getBoolean(
                PROP_ENABLED, true);

        if (!enabled) {
            Log.i(TAG, "Wi-Fi provisioning disabled");
            return;
        }

        // 2. Read configuration
        String ssid = SystemProperties.get(PROP_SSID, "");
        String password = SystemProperties.get(PROP_PASSWORD, "");
        String security = SystemProperties.get(PROP_SECURITY, "WPA2");

        // 3. Validate configuration
        if (ssid.isEmpty()) {
            Log.e(TAG, "SSID is empty");
            return;
        }

        if ("WPA2".equalsIgnoreCase(security)
                && (password.length() < 8 || password.length() > 63)) {
            Log.e(TAG, "Invalid WPA2 password length");
            return;
        }

        Log.i(TAG, "Configuring predefined AP: " + ssid);
        Log.i(TAG, "Security: " + security);

        // 4. Enable Wi-Fi if necessary
        if (!mWifiManager.isWifiEnabled()) {

            Log.i(TAG, "Enabling Wi-Fi");

            if (!mWifiManager.setWifiEnabled(true)) {
                Log.e(TAG, "Unable to enable Wi-Fi");
                return;
            }
        }

        // 5. Create Wi-Fi configuration
        WifiConfiguration config = new WifiConfiguration();

        config.SSID = quote(ssid);
        config.hiddenSSID = false;

        if ("WPA2".equalsIgnoreCase(security)) {

            config.preSharedKey = quote(password);

            config.allowedKeyManagement.set(
                    WifiConfiguration.KeyMgmt.WPA_PSK);

        } else if ("WPA3".equalsIgnoreCase(security)) {

            config.preSharedKey = quote(password);

            config.allowedKeyManagement.set(
                    WifiConfiguration.KeyMgmt.SAE);

        } else if ("OPEN".equalsIgnoreCase(security)) {

            config.allowedKeyManagement.set(
                    WifiConfiguration.KeyMgmt.NONE);

        } else {

            Log.e(TAG, "Unsupported security type: " + security);
            return;
        }

        // 6. Add or update the saved network
        WifiManager.AddNetworkResult result;

        try {
            result = mWifiManager.addNetworkPrivileged(config);

        } catch (SecurityException e) {
            Log.e(TAG, "Missing privileged Wi-Fi permission", e);
            return;

        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Invalid Wi-Fi configuration", e);
            return;
        }

        if (result == null ||
                result.statusCode != WifiManager.AddNetworkResult.STATUS_SUCCESS) {

            Log.e(TAG, "Failed to add Wi-Fi network. Status: " +
                    (result == null ? "null" : result.statusCode));

            return;
        }

        int networkId = result.networkId;

        Log.i(TAG, "Wi-Fi network configured. ID: " + networkId);

        // 7. Enable automatic connection
        boolean success = mWifiManager.enableNetwork(
                networkId, true);

        if (!success) {
            Log.e(TAG, "Failed to enable Wi-Fi network");
            return;
        }

        Log.i(TAG, "Predefined Wi-Fi network enabled");
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\")
                           .replace("\"", "\\\"") + "\"";
    }
}
