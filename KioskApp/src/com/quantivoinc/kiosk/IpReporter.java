package com.quantivoinc.kiosk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import java.net.Inet4Address;

final class IpReporter {
    private static final String TAG = "KioskIpReporter";
    private static final int VID = 0x2341;
    private static final int PID = 0x0074;
    private static final int REQ_SET_IP = 0x01;
    private static final long HEARTBEAT_MS = 15_000;
    private static final long RETRY_MS = 2_000;
    private static final int TIMEOUT_MS = 500;

    private final Context mContext;
    private final HandlerThread mThread = new HandlerThread("KioskIpReporter");
    private Handler mHandler;
    private byte[] mIp = new byte[4];

    private final Runnable mSend = new Runnable() {
        @Override
        public void run() {
            boolean ok = send();
            mHandler.removeCallbacks(this);
            mHandler.postDelayed(this, ok ? HEARTBEAT_MS : RETRY_MS);
        }
    };

    IpReporter(Context context) {
        mContext = context;
    }

    void start() {
        mThread.start();
        mHandler = new Handler(mThread.getLooper());

        ConnectivityManager cm = mContext.getSystemService(ConnectivityManager.class);
        NetworkRequest request = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
                .build();
        cm.registerNetworkCallback(request, new ConnectivityManager.NetworkCallback() {
            @Override
            public void onLinkPropertiesChanged(Network network, LinkProperties lp) {
                byte[] ip = new byte[4];
                for (LinkAddress la : lp.getLinkAddresses()) {
                    if (la.getAddress() instanceof Inet4Address) {
                        ip = la.getAddress().getAddress();
                        break;
                    }
                }
                update(ip);
            }

            @Override
            public void onLost(Network network) {
                update(new byte[4]);
            }
        }, mHandler);

        // The Arduino forgets the address when it resets or is replugged.
        IntentFilter filter = new IntentFilter(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        mContext.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                UsbDevice d = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice.class);
                if (d != null && d.getVendorId() == VID && d.getProductId() == PID) {
                    mHandler.post(mSend);
                }
            }
        }, filter, null, mHandler);

        mHandler.post(mSend);
    }

    private void update(byte[] ip) {
        mIp = ip;
        mHandler.post(mSend);
    }

    /** Returns true when the report was delivered. */
    private boolean send() {
        UsbManager um = mContext.getSystemService(UsbManager.class);
        UsbDevice device = null;
        for (UsbDevice d : um.getDeviceList().values()) {
            if (d.getVendorId() == VID && d.getProductId() == PID) {
                device = d;
                break;
            }
        }
        if (device == null) {
            return false;
        }
        UsbDeviceConnection conn = um.openDevice(device);
        if (conn == null) {
            Log.w(TAG, "openDevice failed");
            return false;
        }
        try {
            byte[] ip = mIp;
            int value = ((ip[0] & 0xff) << 8) | (ip[1] & 0xff);
            int index = ((ip[2] & 0xff) << 8) | (ip[3] & 0xff);
            // 0x40 = host to device, vendor, device recipient.
            int n = conn.controlTransfer(0x40, REQ_SET_IP, value, index, null, 0, TIMEOUT_MS);
            if (n < 0) {
                Log.w(TAG, "vendor request failed: " + n);
                return false;
            }
            Log.i(TAG, "sent ip " + (ip[0] & 0xff) + "." + (ip[1] & 0xff) + "."
                    + (ip[2] & 0xff) + "." + (ip[3] & 0xff));
            return true;
        } finally {
            conn.close();
        }
    }
}
