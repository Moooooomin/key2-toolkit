package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import io.github.moooooomin.key2.common.Tr;

/**
 * Asks GitHub once a day which release is the newest (only the public release list is read; nothing
 * about the phone or the user is sent beyond the request itself) and says when the launcher or the
 * toolkit installed here is older, for a line under the clock that opens the release page.
 */
final class UpdateChecker {

    static final String RELEASE_PAGE = "https://github.com/Moooooomin/key2-toolkit/releases/latest";
    private static final String API = "https://api.github.com/repos/Moooooomin/key2-toolkit/releases/latest";
    private static final String TOOLKIT = "io.github.moooooomin.key2toolkit";
    private static final long EVERY_MS = 20L * 60 * 60 * 1000;
    private static final Pattern LAUNCHER_APK = Pattern.compile("KEY2-Launcher-(\\d+(?:\\.\\d+)*)\\.apk");
    private static final Pattern TOOLKIT_APK = Pattern.compile("KEY2-Toolkit-(\\d+(?:\\.\\d+)*)\\.apk");
    private static final String CHECKED = "update_checked", LAUNCHER = "update_launcher", TOOLKIT_V = "update_toolkit",
            PAGE = "update_page", SKIP = "update_skip";

    /** The checker's own notes among the settings (the clock block asks {@link #notice} by itself). */
    static boolean isOwnNote(String key) { return key != null && key.startsWith("update_"); }
    private static boolean running;

    private UpdateChecker() {
    }

    /** Checks in the background if the last check is old; {@code changed} runs on the main thread afterwards. */
    static void checkIfDue(Context context, Runnable changed) {
        Context app = context.getApplicationContext();
        SharedPreferences p = LauncherPrefs.get(app);
        if (!LauncherPrefs.updateCheck(app) || running || System.currentTimeMillis() - p.getLong(CHECKED, 0) < EVERY_MS) return;
        running = true;
        new Thread(() -> {
            try {
                JSONObject release = new JSONObject(get(API));
                String launcher = "", toolkit = "";
                JSONArray assets = release.optJSONArray("assets");
                for (int i = 0; assets != null && i < assets.length(); i++) {
                    String name = assets.getJSONObject(i).optString("name");
                    Matcher m = LAUNCHER_APK.matcher(name);
                    if (m.matches()) launcher = m.group(1);
                    m = TOOLKIT_APK.matcher(name);
                    if (m.matches()) toolkit = m.group(1);
                }
                p.edit().putLong(CHECKED, System.currentTimeMillis()).putString(LAUNCHER, launcher).putString(TOOLKIT_V, toolkit)
                        .putString(PAGE, release.optString("html_url", RELEASE_PAGE)).apply();
            } catch (Exception ignored) {
                p.edit().putLong(CHECKED, System.currentTimeMillis() - EVERY_MS + 60L * 60 * 1000).apply();   // try again in an hour
            } finally {
                running = false;
                new Handler(Looper.getMainLooper()).post(changed);
            }
        }, "update-check").start();
    }

    /** "새 버전: 런처 0.7.1 · 툴킷 0.6.0", or null when everything here is up to date (or this release was skipped). */
    static AtAGlance.Item notice(Context context) {
        if (!LauncherPrefs.updateCheck(context)) return null;
        SharedPreferences p = LauncherPrefs.get(context);
        String launcher = p.getString(LAUNCHER, ""), toolkit = p.getString(TOOLKIT_V, "");
        String mine = installed(context, context.getPackageName()), myToolkit = installed(context, TOOLKIT);
        boolean newLauncher = !launcher.isEmpty() && newer(launcher, mine);
        boolean newToolkit = !toolkit.isEmpty() && myToolkit != null && newer(toolkit, myToolkit);
        if (!newLauncher && !newToolkit) return null;
        String key = launcher + "/" + toolkit;
        if (key.equals(p.getString(SKIP, ""))) return null;
        String text = Tr.t("새 버전: ") + (newLauncher ? Tr.t("런처 ") + launcher : "") + (newLauncher && newToolkit ? " · " : "")
                + (newToolkit ? Tr.t("툴킷 ") + toolkit : "") + Tr.t(" · 눌러서 받기");
        return new AtAGlance.Item(text, new Intent(Intent.ACTION_VIEW, Uri.parse(p.getString(PAGE, RELEASE_PAGE))));
    }

    /** Hide the notice until a newer release than the one shown now comes out. */
    static void skip(Context context) {
        SharedPreferences p = LauncherPrefs.get(context);
        p.edit().putString(SKIP, p.getString(LAUNCHER, "") + "/" + p.getString(TOOLKIT_V, "")).apply();
    }

    /** True when version a is newer than b ("0.7.10" > "0.7.9"); b null = not installed = not older. */
    static boolean newer(String a, String b) {
        if (b == null) return false;
        String[] x = a.split("\\."), y = b.replaceAll("[^0-9.].*$", "").split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? parse(x[i]) : 0, q = i < y.length ? parse(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String installed(Context context, String pkg) {
        try {
            return context.getPackageManager().getPackageInfo(pkg, 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private static String get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("User-Agent", "KEY2-Launcher");
        try (InputStream in = c.getInputStream()) {
            if (c.getResponseCode() != 200) throw new java.io.IOException("HTTP " + c.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString(StandardCharsets.UTF_8.name());
        } finally {
            c.disconnect();
        }
    }
}
