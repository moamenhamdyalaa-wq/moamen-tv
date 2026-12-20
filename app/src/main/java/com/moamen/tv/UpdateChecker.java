package com.moamen.tv;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Checks the public release feed and installs the new APK from inside the app. */
public class UpdateChecker {

    private static final String TAG = "UpdateChecker";
    private static final String API = "https://api.github.com/repos/moamenhamdyalaa-wq/moamen-tv/releases/latest";
    private static final String PREFS = "moamen_tv_update";
    private static final String KEY_DISMISSED = "dismissed_version";

    public static class Release {
        public int versionCode = 0;
        public String tag = "";
        public String apkUrl = "";
        public String notes = "";
    }

    public static Release fetch() {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(API).openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            if (connection.getResponseCode() != 200) {
                return null;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            connection.disconnect();

            JSONObject json = new JSONObject(sb.toString());
            Release release = new Release();
            release.tag = json.optString("tag_name");
            release.versionCode = parseVersion(release.tag);
            release.notes = json.optString("name");
            if (json.optJSONArray("assets") != null && json.getJSONArray("assets").length() > 0) {
                release.apkUrl = json.getJSONArray("assets").getJSONObject(0).optString("browser_download_url");
            }
            return release;
        } catch (Exception e) {
            Log.w(TAG, "update check failed: " + e.getMessage());
            return null;
        }
    }

    public static int parseVersion(String tag) {
        if (tag == null) {
            return 0;
        }
        StringBuilder digits = new StringBuilder();
        for (char c : tag.toCharArray()) {
            if (Character.isDigit(c)) {
                digits.append(c);
            } else if (digits.length() > 0) {
                break;
            }
        }
        try {
            return digits.length() == 0 ? 0 : Integer.parseInt(digits.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    public static boolean isDismissed(Context context, int versionCode) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_DISMISSED, 0) >= versionCode;
    }

    public static void dismiss(Context context, int versionCode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_DISMISSED, versionCode).apply();
    }

    public static void startUpdate(Activity activity, Release release) {
        if (release == null || release.apkUrl.isEmpty()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(settings);
            return;
        }
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(release.apkUrl));
        request.setTitle("Moamen TV " + release.tag);
        request.setDescription("تنزيل نسخة جديدة من التطبيق");
        request.setMimeType("application/vnd.android.package-archive");
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setDestinationInExternalFilesDir(activity,
                Environment.DIRECTORY_DOWNLOADS, "moamen-tv-" + release.tag + ".apk");
        DownloadManager manager = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
        if (manager != null) {
            manager.enqueue(request);
        }
    }
}
