package com.ifind.alive;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class IfindAliveService extends Service implements LocationListener {
    private static final String PREFS = "ifind_alive";
    private static final String SUPABASE_URL = "https://gxnqphbhscgcmzxbxwoj.supabase.co";
    private static final String SUPABASE_KEY = "sb_publishable_vibzQT_z8qhrj8lhxKP_DQ_c8C7fEMy";
    private static final long MAX_LOCATION_AGE_MS = 120000L;
    private static final long HEARTBEAT_MS = 300000L;
    private static final float MIN_MOVE_METERS = 15f;

    private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private boolean updatesStarted = false;
    private boolean sending = false;
    private Location lastAccepted = null;
    private double lastSentLat = 0;
    private double lastSentLng = 0;
    private long lastSentAt = 0;

    private final Runnable retryTask = new Runnable() {
        @Override public void run() {
            if (!isEnabled()) { stopSelf(); return; }
            retryPending();
            if (lastAccepted != null && System.currentTimeMillis() - lastSentAt >= HEARTBEAT_MS) {
                queueLocation(lastAccepted, true);
            }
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
        handler.postDelayed(retryTask, 60000);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (!isEnabled()) {
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        startLocationUpdates();
        retryPending();
        return START_STICKY;
    }

    private boolean isEnabled() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String icode = prefs.getString("icode", "");
        return prefs.getBoolean("enabled", false) && icode != null && !icode.isEmpty();
    }

    private synchronized void startLocationUpdates() {
        if (locationManager == null || updatesStarted || !isEnabled()) return;
        boolean started = false;
        if (Build.VERSION.SDK_INT >= 31) {
            started = requestProvider(LocationManager.FUSED_PROVIDER) || started;
        }
        started = requestProvider(LocationManager.GPS_PROVIDER) || started;
        started = requestProvider(LocationManager.NETWORK_PROVIDER) || started;
        updatesStarted = started;
    }

    private boolean requestProvider(String provider) {
        try {
            if (locationManager.getProvider(provider) == null) return false;
            if (!locationManager.isProviderEnabled(provider)) return false;
            locationManager.requestLocationUpdates(provider, 60000, 10f, this, Looper.getMainLooper());
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    @Override public synchronized void onLocationChanged(Location location) {
        if (location == null || !isEnabled()) return;
        long age = System.currentTimeMillis() - location.getTime();
        if (location.getTime() <= 0 || age > MAX_LOCATION_AGE_MS || age < -30000) return;
        if (!location.hasAccuracy() || location.getAccuracy() <= 0 || location.getAccuracy() > 1000) return;
        if (lastAccepted != null) {
            long gap = location.getTime() - lastAccepted.getTime();
            if (gap >= 0 && gap < 30000 && location.getAccuracy() > lastAccepted.getAccuracy() + 20) return;
            if (gap < 0) return;
        }
        lastAccepted = new Location(location);
        queueLocation(location, false);
    }

    private int batteryPct() {
        try {
            Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bi != null) {
                int level = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bi.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                if (level >= 0 && scale > 0) return Math.round(level * 100f / scale);
            }
        } catch (Exception ignored) {}
        return -1;
    }

    private synchronized void queueLocation(Location location, boolean heartbeat) {
        if (!isEnabled()) return;
        long now = System.currentTimeMillis();
        if (!heartbeat && lastSentAt > 0 && now - lastSentAt < HEARTBEAT_MS) {
            float[] result = new float[1];
            Location.distanceBetween(lastSentLat, lastSentLng, location.getLatitude(), location.getLongitude(), result);
            if (result[0] < MIN_MOVE_METERS) return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String icode = prefs.getString("icode", "");
        if (icode == null || icode.isEmpty()) return;
        String phoneType = prefs.getString("phone_type", "");
        int battery = batteryPct();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        String capturedAt = fmt.format(new Date(location.getTime()));
        String json = "{"
            + "\"icode\":\"" + esc(icode) + "\","
            + "\"lat\":" + location.getLatitude() + ","
            + "\"lng\":" + location.getLongitude() + ","
            + "\"latitude\":" + location.getLatitude() + ","
            + "\"longitude\":" + location.getLongitude() + ","
            + "\"accuracy\":" + Math.round(location.getAccuracy()) + ","
            + (battery >= 0 ? "\"battery_pct\":" + battery + "," : "")
            + "\"captured_at\":\"" + capturedAt + "\","
            + "\"phone_type\":\"" + esc(phoneType) + "\""
            + "}";
        lastSentLat = location.getLatitude();
        lastSentLng = location.getLongitude();
        lastSentAt = now;
        prefs.edit().putString("pending_json", json).apply();
        send(json);
    }

    private void retryPending() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String json = prefs.getString("pending_json", "");
        if (json != null && !json.isEmpty()) send(json);
    }

    private synchronized void send(final String json) {
        if (sending || sender.isShutdown()) return;
        sending = true;
        sender.execute(new Runnable() {
            @Override public void run() {
                HttpURLConnection conn = null;
                boolean success = false;
                try {
                    URL url = new URL(SUPABASE_URL + "/rest/v1/ifind_locations?on_conflict=icode");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(15000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("apikey", SUPABASE_KEY);
                    conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_KEY);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal");
                    OutputStream out = conn.getOutputStream();
                    out.write(json.getBytes(StandardCharsets.UTF_8));
                    out.close();
                    int code = conn.getResponseCode();
                    success = code >= 200 && code < 300;
                } catch (Exception ignored) {
                } finally {
                    if (conn != null) conn.disconnect();
                }
                synchronized (IfindAliveService.this) { sending = false; }
                SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
                String pending = prefs.getString("pending_json", "");
                if (success && json.equals(pending)) {
                    prefs.edit().remove("pending_json").apply();
                } else if (pending != null && !pending.isEmpty() && !pending.equals(json)) {
                    send(pending);
                }
            }
        });
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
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
        updatesStarted = false;
        sender.shutdown();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override public void onProviderEnabled(String provider) {
        updatesStarted = false;
        startLocationUpdates();
    }

    @Override public void onProviderDisabled(String provider) {
        updatesStarted = false;
        startLocationUpdates();
    }
}
