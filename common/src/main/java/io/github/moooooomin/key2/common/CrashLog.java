package io.github.moooooomin.key2.common;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Keeps the last few crashes in the app's own files (never sent anywhere), so a user can copy them
 * with the phone details from the settings and paste them into a bug report or a forum comment.
 */
public final class CrashLog {

    private static final String FILE = "crash-log.txt";
    private static final int MAX_BYTES = 24 * 1024;

    private CrashLog() {
    }

    /** Call once from Application.onCreate. */
    public static void install(Context context) {
        Context app = context.getApplicationContext();
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                record(app, thread, error);
            } catch (Throwable ignored) {
                // never get in the way of the crash itself
            }
            if (previous != null) previous.uncaughtException(thread, error);
        });
    }

    private static void record(Context app, Thread thread, Throwable error) throws IOException {
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        String entry = "=== " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())
                + " · " + version(app) + " · thread " + thread.getName() + "\n" + trace + "\n";
        File file = new File(app.getFilesDir(), FILE);
        String old = file.exists() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "";
        String all = entry + old;
        if (all.length() > MAX_BYTES) all = all.substring(0, MAX_BYTES);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(all.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** The phone details and the saved crashes (newest first). */
    public static String text(Context context) {
        StringBuilder b = new StringBuilder();
        b.append(context.getApplicationInfo().loadLabel(context.getPackageManager())).append(' ').append(version(context)).append('\n')
                .append("Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                .append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(" · ").append(Build.DISPLAY).append("\n\n");
        File file = new File(context.getFilesDir(), FILE);
        try {
            b.append(file.exists() ? new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8) : "(no crash recorded)\n");
        } catch (IOException e) {
            b.append("(can't read the log)\n");
        }
        return b.toString();
    }

    /** True when at least one crash is saved. */
    public static boolean hasCrashes(Context context) {
        return new File(context.getFilesDir(), FILE).length() > 0;
    }

    /** Copies {@link #text} to the clipboard and says so. */
    public static void copy(Context context, String toast) {
        ClipboardManager cm = context.getSystemService(ClipboardManager.class);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("crash log", text(context)));
        Toast.makeText(context, toast, Toast.LENGTH_SHORT).show();
    }

    public static void clear(Context context) {
        //noinspection ResultOfMethodCallIgnored
        new File(context.getFilesDir(), FILE).delete();
    }

    private static String version(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }
}
