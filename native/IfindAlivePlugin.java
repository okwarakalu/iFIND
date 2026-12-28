package com.ifind.alive;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.core.content.ContextCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import com.getcapacitor.PluginResult;
import androidx.activity.result.ActivityResult;

import java.util.ArrayList;
import java.util.List;

@CapacitorPlugin(
    name = "IfindAlive",
    permissions = {
        @Permission(
            alias = "location",
            strings = {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            }
        ),
        @Permission(
            alias = "notifications",
            strings = { Manifest.permission.POST_NOTIFICATIONS }
        )
    }
)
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
        String saved = prefs.getString("icode", "");
        result.put("icodeSaved", saved != null && !saved.isEmpty());
        return result;
    }

    @PluginMethod
    public void getAliveStatus(PluginCall call) {
        call.resolve(status());
    }

    @PluginMethod
    public void requestAlivePermissions(PluginCall call) {
        String stage = call.getString("stage", "foreground");
        if ("background".equals(stage)) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                call.resolve(status());
                return;
            }
            if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)
                && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                call.reject("Grant foreground location first");
                return;
            }
            try {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + getContext().getPackageName()));
                startActivityForResult(call, intent, "settingsCallback");
            } catch (Exception e) {
                call.reject("Could not open iFIND settings");
            }
            return;
        }
        List<String> aliases = new ArrayList<>();
        if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) aliases.add("location");
        if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) {
            aliases.add("notifications");
        }
        if (aliases.isEmpty()) {
            call.resolve(status());
            return;
        }
        requestPermissionForAliases(aliases.toArray(new String[0]), call, "permissionCallback");
    }

    @PermissionCallback
    private void permissionCallback(PluginCall call) {
        call.resolve(status());
    }

    @ActivityCallback
    private void settingsCallback(PluginCall call, ActivityResult result) {
        if (call != null) call.resolve(status());
    }

    @PluginMethod
    public void requestBatteryUnrestricted(PluginCall call) {
        PowerManager power = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
        boolean unrestricted = power != null && power.isIgnoringBatteryOptimizations(getContext().getPackageName());
        if (unrestricted) {
            call.resolve(status());
            return;
        }
        try {
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + getContext().getPackageName()));
            startActivityForResult(call, intent, "settingsCallback");
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                fallback.setData(Uri.parse("package:" + getContext().getPackageName()));
                startActivityForResult(call, fallback, "settingsCallback");
            } catch (Exception ignored) {
                call.reject("Could not open battery settings");
            }
        }
    }

    @PluginMethod
    public void startAlive(PluginCall call) {
        String icode = call.getString("icode", "");
        String phoneType = call.getString("phoneType", "");
        if (icode == null || icode.trim().isEmpty()) {
            call.reject("iCODE required");
            return;
        }
        if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)
            && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            call.reject("Location permission required");
            return;
        }
        SharedPreferences prefs = getContext().getSharedPreferences("ifind_alive", Context.MODE_PRIVATE);
        String oldIcode = prefs.getString("icode", "");
        SharedPreferences.Editor editor = prefs.edit()
            .putBoolean("enabled", true)
            .putString("icode", icode.trim())
            .putString("phone_type", phoneType == null ? "" : phoneType);
        if (oldIcode == null || !oldIcode.equals(icode.trim())) {
            editor.remove("pending_json");
        }
        editor.apply();
        try {
            Intent service = new Intent(getContext(), IfindAliveService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                getContext().startForegroundService(service);
            } else {
                getContext().startService(service);
            }
        } catch (Exception e) {
            prefs.edit().putBoolean("enabled", false).apply();
            call.reject("iFIND ALIVE could not start: " + e.getMessage());
            return;
        }
        call.resolve(status());
    }

    @PluginMethod
    public void stopAlive(PluginCall call) {
        SharedPreferences prefs = getContext().getSharedPreferences("ifind_alive", Context.MODE_PRIVATE);
        prefs.edit()
            .putBoolean("enabled", false)
            .remove("pending_json")
            .apply();
        try {
            getContext().stopService(new Intent(getContext(), IfindAliveService.class));
        } catch (Exception ignored) {}
        call.resolve(status());
    }

    @PluginMethod
    public void openPowerPage(PluginCall call) {
        String[][] pages = {
            {"com.transsion.phonemanager",
             "com.transsion.phonemanager.autoboot.AutoBootActivity"},
            {"com.transsion.phonemanager",
             "com.transsion.phonemanager.startupmgr.StartupMgrActivity"},
            {"com.transsion.phonemanager",
             "com.transsion.phonemanager.power.PowerActivity"}
        };
        for (String[] page : pages) {
            try {
                Intent intent = new Intent();
                intent.setComponent(new ComponentName(page[0], page[1]));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(intent);
                JSObject result = status();
                result.put("opened", true);
                call.resolve(result);
                return;
            } catch (Exception ignored) {}
        }
        try {
            Intent fallback = new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            fallback.setData(Uri.parse(
                "package:" + getContext().getPackageName()));
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(fallback);
        } catch (Exception ignored) {}
        JSObject result = status();
        result.put("opened", false);
        call.resolve(result);
    }
}
