package com.myapp.autoreply;

import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.os.Build;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.database.Cursor;
import android.net.Uri;
import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;
import org.json.JSONObject;

/**
 * Looks for a new version on GitHub (a small update.json file in a public repo), tells the user, and downloads the APK.
 * The version number of a release is its tag, for example "v15".
 */
final class UpdateChecker {
    /** The public repo where you publish releases. */
    static final String REPO = "sknasim1502/rupsy-updates";
    private static final long EVERY = 6 * 3600_000L;

    static long current(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** The version name people see, like 1.0. */
    static String currentName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    static long available(Context c) { return Store.prefs(c).getLong("update_code", 0); }
    static boolean hasUpdate(Context c) { return available(c) > current(c); }

    static void checkIfDue(Context c) {
        if (System.currentTimeMillis() - Store.prefs(c).getLong("update_checked", 0) < EVERY) return;
        check(c);
    }

    /**
     * Reads update.json from the update repo (a plain file, so GitHub's API limit does not apply).
     * Returns a short message for the screen. Run on a background thread.
     */
    static String check(Context c) {
        SharedPreferences p = Store.prefs(c);
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL("https://raw.githubusercontent.com/" + REPO
                    + "/main/update.json?t=" + System.currentTimeMillis()).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", "Rupsy");
            int code = conn.getResponseCode();
            if (code == 404) {
                p.edit().putLong("update_checked", System.currentTimeMillis()).apply();
                return "No update has been published yet.";
            }
            if (code != 200) return "Could not check (error " + code + "). Try again in a few minutes.";
            String body;
            try (InputStream in = conn.getInputStream(); Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
                body = s.hasNext() ? s.next() : "";
            }
            JSONObject info = new JSONObject(body);
            long version = info.getLong("code");
            String apk = info.getString("url");
            String name = info.optString("name", "Version " + version);
            String notes = info.optString("notes", "");
            if (notes.length() > 600) notes = notes.substring(0, 600) + "...";
            p.edit().putLong("update_code", version).putString("update_url", apk)
                    .putString("update_name", name).putString("update_notes", notes)
                    .putLong("update_checked", System.currentTimeMillis()).apply();
            if (version > current(c)) {
                if (p.getLong("update_notified", 0) < version) {
                    p.edit().putLong("update_notified", version).apply();
                    notifyNew(c, name);
                }
                return "New version available.";
            }
            return "You have the latest version.";
        } catch (Exception e) {
            return "Could not check: " + e.getMessage();
        }
    }

    private static void notifyNew(Context c, String name) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("updates", "App updates",
                    NotificationManager.IMPORTANCE_DEFAULT));
            PendingIntent open = PendingIntent.getActivity(c, 3, new Intent(c, UpdateActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            nm.notify(3, new Notification.Builder(c, "updates")
                    .setSmallIcon(R.drawable.ic_tile)
                    .setContentTitle("Rupsy update available")
                    .setContentText("A new version is ready. Tap to install")
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build());
        } catch (Exception ignored) { }
    }

    /** One file name for each version, so an old download can never be mistaken for the new one. */
    static File apkFile(Context c) { return new File(c.getExternalFilesDir(null), "update-" + available(c) + ".apk"); }

    private static void deleteOldApks(Context c) {
        File[] all = c.getExternalFilesDir(null).listFiles();
        if (all == null) return;
        for (File f : all) if (f.getName().startsWith("update") && f.getName().endsWith(".apk")) f.delete();
    }

    /** True if the downloaded file really is the version we expect. */
    static boolean apkMatches(Context c) {
        try {
            android.content.pm.PackageInfo i = c.getPackageManager().getPackageArchiveInfo(apkFile(c).getPath(), 0);
            return i != null && (Build.VERSION.SDK_INT >= 28 ? i.getLongVersionCode() : i.versionCode) == available(c);
        } catch (Exception e) {
            return false;
        }
    }

    static void download(Context c) {
        SharedPreferences p = Store.prefs(c);
        String url = p.getString("update_url", "");
        if (url.isEmpty()) return;
        DownloadManager dm = c.getSystemService(DownloadManager.class);
        long old = p.getLong("upd_id", -1);
        if (old != -1) { try { dm.remove(old); } catch (Exception ignored) { } }
        deleteOldApks(c);
        DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url))
                .setTitle("Rupsy update")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setDestinationInExternalFilesDir(c, null, apkFile(c).getName());
        p.edit().putLong("upd_id", dm.enqueue(r)).putLong("upd_for", available(c)).apply();
    }

    /** {state, percent}: state 0 = nothing, 1 = downloading, 2 = ready to install, 3 = failed. */
    static int[] progress(Context c) {
        SharedPreferences p = Store.prefs(c);
        long id = p.getLong("upd_id", -1);
        if (id == -1 || p.getLong("upd_for", 0) != available(c)) return new int[]{0, 0};
        try (Cursor q = c.getSystemService(DownloadManager.class).query(new DownloadManager.Query().setFilterById(id))) {
            if (q == null || !q.moveToFirst()) return new int[]{0, 0};
            int status = q.getInt(q.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if (status == DownloadManager.STATUS_SUCCESSFUL) return new int[]{apkFile(c).exists() ? 2 : 0, 100};
            if (status == DownloadManager.STATUS_FAILED) return new int[]{3, 0};
            long got = q.getLong(q.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            long total = q.getLong(q.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            return new int[]{1, total > 0 ? (int) (got * 100 / total) : 0};
        } catch (Exception e) {
            return new int[]{0, 0};
        }
    }
}
