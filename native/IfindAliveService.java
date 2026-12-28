package com.ifind.alive;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class IfindAliveService extends Service implements LocationListener {
    private static final String PREFS = "ifind_alive";
    private static final String SUPABASE_URL = "https://gxnqphbhscgcmzxbxwoj.supabase.co";
    private static final String SUPABASE_KEY = "sb_publishable_vibzQT_z8qhrj8lhxKP_DQ_c8C7fEMy";
    private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable retryTask = new Runnable() {
        @Override public void run() {
            retryPending();
            handler.postDelayed(this, 60000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(1001, notification);
        }
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        startLocationUpdates();
        handler.postDelayed(retryTask, 60000);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startLocationUpdates();
        retryPending();
        return START_STICKY;
    }

    private void startLocationUpdates() {
        if (locationManager == null) return;
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 60000, 25f, this, Looper.getMainLooper());
                Location last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (last != null) onLocationChanged(last);
            }
        } catch (SecurityException ignored) {}
        try {
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 60000, 25f, this, Looper.getMainLooper());
                Location last = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (last != null) onLocationChanged(last);
            }
        } catch (SecurityException ignored) {}
    }

    @Override public void onLocationChanged(Location location) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!prefs.getBoolean("enabled", false)) return;
        String icode = prefs.getString("icode", "");
        if (icode == null || icode.isEmpty()) return;
        String phoneType = prefs.getString("phone_type", "");
        String json = "{"
            + "\"icode\":\"" + esc(icode) + "\","
            + "\"latitude\":" + location.getLatitude() + ","
            + "\"longitude\":" + location.getLongitude() + ","
            + "\"accuracy\":" + Math.round(location.getAccuracy()) + ","
            + "\"address\":\"\","
            + "\"phone_type\":\"" + esc(phoneType) + "\""
            + "}";
        prefs.edit().putString("pending_json", json).apply();
        send(json);
    }

    private void retryPending() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String json = prefs.getString("pending_json", "");
        if (json != null && !json.isEmpty()) send(json);
    }

    private void send(final String json) {
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(SUPABASE_URL + "/rest/v1/ifind_locations");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(15000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("apikey", SUPABASE_KEY);
                    conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Prefer", "return=minimal");
                    OutputStream out = conn.getOutputStream();
                    out.write(json.getBytes(StandardCharsets.UTF_8));
                    out.close();
                    int code = conn.getResponseCode();
                    if (code >= 200 && code < 300) {
                        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
                        if (json.equals(prefs.getString("pending_json", ""))) {
                            prefs.edit().remove("pending_json").apply();
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }    private String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                "ifind_alive",
                "iFIND ALIVE",
                NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("iFIND ALIVE protection");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent openIntent = getPackageManager().getLaunchIntentForPackage(getPackageName());
        PendingIntent pendingIntent = null;
        if (openIntent != null) {
            pendingIntent = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
        }
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, "ifind_alive");
        } else {
            builder = new Notification.Builder(this);
        }
        builder.setContentTitle("iFIND ALIVE")
            .setContentText("iFIND ALIVE is protecting this device")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setOnlyAlertOnce(true);
        if (pendingIntent != null) builder.setContentIntent(pendingIntent);
        return builder.build();
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(retryTask);
        if (locationManager != null) {
            try { locationManager.removeUpdates(this); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) { startLocationUpdates(); }
    @Override public void onProviderDisabled(String provider) {}
}
