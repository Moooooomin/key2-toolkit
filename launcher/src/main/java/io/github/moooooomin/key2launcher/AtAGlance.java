package io.github.moooooomin.key2launcher;

import android.Manifest;
import android.app.AlarmManager;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import io.github.moooooomin.key2.common.Tr;

/** The next alarm and the next calendar event, for a line under the clock (like Pixel's At a Glance). */
final class AtAGlance {

    /** Something coming up: what to show and what opens when it is tapped. */
    static final class Item {
        final String text;
        final Intent open;

        Item(String text, Intent open) {
            this.text = text;
            this.open = open;
        }
    }

    private AtAGlance() {
    }

    /** "알람 내일 07:00", or null when no alarm is set in the next 24 hours. */
    static Item nextAlarm(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        AlarmManager.AlarmClockInfo info = am == null ? null : am.getNextAlarmClock();
        if (info == null) return null;
        long at = info.getTriggerTime();
        if (at - System.currentTimeMillis() > 24 * 3600_000L) return null;
        Intent open = new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS);
        return new Item(Tr.t("알람 ") + when(at), open);
    }

    static boolean calendarAllowed(Context context) {
        return context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    /** "14:00 팀 회의" (or "지금 · 팀 회의"), the next timed event in the next 24 hours, or null. */
    static Item nextEvent(Context context) {
        if (!calendarAllowed(context)) return null;
        long now = System.currentTimeMillis();
        Uri.Builder uri = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri, now - 3600_000L);
        ContentUris.appendId(uri, now + 24 * 3600_000L);
        String[] cols = {CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
                CalendarContract.Instances.EVENT_ID};
        try (Cursor c = context.getContentResolver().query(uri.build(), cols,
                CalendarContract.Instances.ALL_DAY + "=0 AND " + CalendarContract.Instances.END + ">?",
                new String[] {String.valueOf(now)}, CalendarContract.Instances.BEGIN + " ASC")) {
            if (c == null || !c.moveToFirst()) return null;
            String title = c.getString(0);
            long begin = c.getLong(1), end = c.getLong(2), id = c.getLong(3);
            Intent open = new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end);
            String name = title == null || title.isEmpty() ? Tr.t("일정") : title;
            return new Item((begin <= now ? Tr.t("지금") : when(begin)) + " · " + name, open);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** "07:00" today, "내일 07:00" tomorrow. */
    static String when(long at) {
        Calendar today = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(at);
        String time = new SimpleDateFormat("HH:mm", Locale.KOREA).format(new Date(at));
        boolean sameDay = today.get(Calendar.YEAR) == then.get(Calendar.YEAR)
                && today.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR);
        return sameDay ? time : Tr.t("내일 ") + time;
    }
}
