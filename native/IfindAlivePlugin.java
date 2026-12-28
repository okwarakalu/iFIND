package com.ifind.alive;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.util.ArrayList;
import java.util.List;

@CapacitorPlugin(name = "IfindAlive")
public class IfindAlivePlugin extends Plugin {

    private boolean granted(String permission) {
        return ContextCompat.checkSelfPermission(getContext(), permission) == PackageManager.PERMISSION_GRANTED;
    }

    private JSObject status() {
        JSObject result = new JSObject();
        result.put("fineLocation", granted(Manifest.permission.ACCESS_FINE_LOCATION));
        result.put("coarseLocation", granted(Manifest.permission.ACCESS_COARSE_LOCATION));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            result.put("backgroundLocation", granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION));
        } else {
            result.put("backgroundLocation", granted(Manifest.permission.ACCESS_FINE_LOCATION));
        }
        if (Build.VERSION.SDK_INT >= 33) {
            result.put("notifications", granted(Manifest.permission.POST_NOTIFICATIONS));
        } else {
            result.put("notifications", true);
        }
        PowerManager power = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
        result.put("batteryUnrestricted", power != null && power.isIgnoringBatteryOptimizations(getContext().getPackageName()));
        SharedPreferences prefs = getContext().getSharedPreferences("ifind_alive", Context.MODE_PRIVATE);
        result.put("enabled", prefs.getBoolean("enabled", false));
        result.put("icodeSaved", prefs.getString("icode", "") != null && !prefs.getString("icode", "").isEmpty());
        return result;
    }

    @PluginMethod
    public void getAliveStatus(PluginCall call) {
        call.resolve(status());
    }

    @PluginMethod
    public void requestAlivePermissions(PluginCall call) {
        String stage = call.getString("stage", "foreground");
        List<String> permissions = new ArrayList<>();
        if ("background".equals(stage)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && !granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                permissions.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION);
            }
        } else {
            if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            if (!granted(Manifest.permission.ACCESS_COARSE_LOCATION)) permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (!permissions.isEmpty() && getActivity() != null) {
            ActivityCompat.requestPermissions(
                getActivity(),
                permissions.toArray(new String[0]),
                4101
            );
        }
        call.resolve(status());
    }

    @PluginMethod
    public void requestBatteryUnrestricted(PluginCall call) {
        PowerManager power = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
        boolean unrestricted = power != null && power.isIgnoringBatteryOptimizations(getContext().getPackageName());
        if (!unrestricted && getActivity() != null) {
            try {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(Uri.parse("package:" + getContext().getPackageName()));
                getActivity().startActivity(intent);
            } catch (Exception ignored) {}
        }
        call.resolve(status());
    }

    @PluginMethod
    public void startAlive(PluginCall call) {
        String icode = call.getString("icode", "");
        String phoneType = call.getString("phoneType", "");
        if (icode == null || icode.isEmpty()) {
            call.reject("iCODE required");
            return;
        }
        SharedPreferences prefs = getContext().getSharedPreferences("ifind_alive", Context.MODE_PRIVATE);
        prefs.edit()
            .putBoolean("enabled", true)
            .putString("icode", icode)
            .putString("phone_type", phoneType == null ? "" : phoneType)
            .apply();
        Intent service = new Intent(getContext(), IfindAliveService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getContext().startForegroundService(service);
        } else {
            getContext().startService(service);
        }
        call.resolve(status());
    }

    @PluginMethod
    public void stopAlive(PluginCall call) {
        SharedPreferences prefs = getContext().getSharedPreferences("ifind_alive", Context.MODE_PRIVATE);
        prefs.edit().putBoolean("enabled", false).apply();
        getContext().stopService(new Intent(getContext(), IfindAliveService.class));
        call.resolve(status());
    }
}
