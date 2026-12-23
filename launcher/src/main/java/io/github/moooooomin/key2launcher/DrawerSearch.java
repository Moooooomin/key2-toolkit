package io.github.moooooomin.key2launcher;

import android.Manifest;
import android.app.SearchManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.moooooomin.key2.common.R;
import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.calc.Calc;
import io.github.moooooomin.key2.common.search.HangulSearch;
import io.github.moooooomin.key2.common.search.SettingsPages;

/**
 * What the drawer's search finds besides apps: a sum, contacts (only when turned on, with the
 * permission), Android's settings pages and a web search. Everything but the web search stays on
 * the phone, and that one only runs when it is chosen.
 */
final class DrawerSearch {

    static final class Hit {
        final int icon;
        final String title, detail;
        final Runnable run;

        Hit(int icon, String title, String detail, Runnable run) {
            this.icon = icon;
            this.title = title;
            this.detail = detail;
            this.run = run;
        }
    }

    private static final ExecutorService reader = Executors.newSingleThreadExecutor();
    private static final int MAX_CONTACTS = 4, MAX_SETTINGS = 3;

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    /** {name, number}. */
    private List<String[]> contacts = Collections.emptyList();

    DrawerSearch(Context context) {
        this.context = context;
    }

    static boolean contactsOn(Context c) {
        return LauncherPrefs.searchContacts(c) && c.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
    }

    /** Reads the contacts again in the background (when the drawer opens); {@code done} runs if there are any. */
    void prepare(Runnable done) {
        if (!contactsOn(context)) {
            contacts = Collections.emptyList();
            return;
        }
        Context app = context.getApplicationContext();
        reader.execute(() -> {
            List<String[]> read = new ArrayList<>();
            try (Cursor c = app.getContentResolver().query(Phone.CONTENT_URI, new String[] {Phone.DISPLAY_NAME, Phone.NUMBER},
                    null, null, Phone.DISPLAY_NAME + " ASC")) {
                while (c != null && c.moveToNext() && read.size() < 3000) {
                    if (c.getString(0) != null && c.getString(1) != null) read.add(new String[] {c.getString(0), c.getString(1)});
                }
            } catch (RuntimeException ignored) {
                // no contacts app
            }
            main.post(() -> {
                contacts = read;
                if (!read.isEmpty()) done.run();
            });
        });
    }

    /** The answer to a sum such as "12*3", or null. Shown above the apps. */
    Hit sum(String query) {
        if (!Calc.looksLikeMath(query)) return null;
        Double value = Calc.evaluate(query);
        if (value == null) return null;
        String result = Calc.format(value);
        return new Hit(R.drawable.ic_m3_tune, "= " + result, Tr.t("Enter: 결과 복사"), () -> {
            context.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(Tr.t("계산 결과"), result));
            if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(context, result + Tr.t(" 복사했습니다"), Toast.LENGTH_SHORT).show();   // 13+ shows it itself
        });
    }

    /** Contacts, settings pages and the web search, for below the apps. */
    List<Hit> more(String query) {
        List<Hit> out = new ArrayList<>();
        for (String[] c : contacts) {
            if (out.size() >= MAX_CONTACTS) break;
            if (HangulSearch.matches(c[0], query)) {
                out.add(new Hit(R.drawable.ic_m3_call, c[0], c[1], () -> open(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", c[1], null)))));
            }
        }
        for (SettingsPages.Page page : SettingsPages.find(query, MAX_SETTINGS)) {
            out.add(new Hit(R.drawable.ic_m3_settings, page.name, Tr.t("설정"), () -> open(new Intent(page.action))));
        }
        out.add(new Hit(R.drawable.ic_m3_language, Tr.t("웹에서 '") + query + Tr.t("' 검색"), null, () -> {
            try {
                context.startActivity(new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException e) {
                open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(query))));
            }
        }));
        return out;
    }

    private void open(Intent intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(context, Tr.t("열 수 없습니다"), Toast.LENGTH_SHORT).show();
        }
    }
}
