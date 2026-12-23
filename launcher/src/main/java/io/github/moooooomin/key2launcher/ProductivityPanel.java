package io.github.moooooomin.key2launcher;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.hub.HubTab;
import io.github.moooooomin.key2.common.Tr;

/**
 * The BlackBerry Launcher's productivity tab: from a handle on the right edge, a panel with the
 * notification Hub (from the KEY2 toolkit, see {@link HubTab}), the week's events, a to-do list and
 * favourite (starred) contacts. To-dos stay on the phone.
 */
final class ProductivityPanel extends FrameLayout {

    interface Host {
        /** Asks for a permission; {@code granted} runs if the user allows it. */
        void requestPermission(String permission, Runnable granted);

        void onPanelClosed();
    }

    // Saved tab ids (prefs "tab"): kept stable; ORDER says where each sits in the segmented control.
    static final int TAB_EVENTS = 0, TAB_TODO = 1, TAB_CONTACTS = 2, TAB_HUB = 3;
    /** The notification Hub comes first: it is the one tab that changes by itself and is worked from the keyboard. */
    private static final int[] ORDER = {TAB_HUB, TAB_EVENTS, TAB_TODO, TAB_CONTACTS};
    private static final String[] LABELS = {Tr.t("알림"), Tr.t("일정"), Tr.t("할 일"), Tr.t("연락처")};
    private final Host host;
    private final MaterialCardView sheet;
    private final LinearLayout list;
    private final HubTab hub;
    private final SharedPreferences prefs;
    private final int touchSlop;
    private int tab;
    private float downX, downY;
    private boolean swiping, closing;

    ProductivityPanel(Context context, int topInset, int bottomInset, Host host) {
        super(context);
        this.host = host;
        prefs = context.getSharedPreferences("productivity", Context.MODE_PRIVATE);
        int saved = prefs.getInt("tab", TAB_EVENTS);
        tab = position(saved) >= 0 ? saved : TAB_EVENTS;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setBackgroundColor(0x66000000);
        setClickable(true);
        setOnClickListener(v -> close());

        sheet = new MaterialCardView(context);
        sheet.setCardElevation(M3.dp(context, 8));
        sheet.setStrokeWidth(0);
        sheet.setRadius(M3.dp(context, 28));
        sheet.setCardBackgroundColor(M3.color(context, R.attr.colorSurfaceContainer));
        sheet.setClickable(true);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        // The sheet sticks 28 dp past the right edge (only its left corners are rounded): keep the content clear of it.
        box.setPadding(M3.dp(context, 16), M3.dp(context, 16) + topInset, M3.dp(context, 16 + 28), M3.dp(context, 12) + bottomInset);
        TextView title = M3.textView(context, Tr.t("생산성 탭"), R.attr.textAppearanceTitleLarge, R.attr.colorOnSurface);
        box.addView(title);
        View tabs = M3.segmented(context, LABELS, position(tab), i -> {
            tab = ORDER[i];
            prefs.edit().putInt("tab", tab).apply();
            refresh();
        });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = M3.dp(context, 12);
        tlp.bottomMargin = M3.dp(context, 8);
        box.addView(tabs, tlp);
        ScrollView scroll = new ScrollView(context);
        list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        hub = new HubTab(context, list);
        box.addView(hub.hint());
        scroll.addView(list);
        box.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        sheet.addView(box);
        LayoutParams lp = new LayoutParams(Math.round(context.getResources().getDisplayMetrics().widthPixels * 0.86f),
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END);
        lp.setMarginEnd(-M3.dp(context, 28));   // square off the right edge: the rounded corners only show on the left
        addView(sheet, lp);
        refresh();
        sheet.setTranslationX(lp.width);
        post(() -> sheet.animate().translationX(0).setDuration(220).start());
    }

    void close() {
        if (closing) return;
        closing = true;
        getContext().getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getWindowToken(), 0);
        sheet.animate().translationX(sheet.getWidth()).setDuration(180).withEndAction(() -> {
            if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
            host.onPanelClosed();
        }).start();
    }

    /** Swipe right on the panel to close it. */
    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                swiping = false;
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX, dy = e.getY() - downY;
                if (dx > touchSlop * 2 && dx > Math.abs(dy) * 1.5f) swiping = true;
                break;
            default:
                break;
        }
        return swiping;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!swiping) return super.onTouchEvent(e);
        float dx = Math.max(0, e.getX() - downX);
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            sheet.setTranslationX(dx);
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            if (dx > sheet.getWidth() * 0.3f) close(); else sheet.animate().translationX(0).setDuration(150).start();
            swiping = false;
        }
        return true;
    }

    void refresh() {
        if (tab != TAB_HUB) hub.hide();
        list.removeAllViews();
        switch (tab) {
            case TAB_HUB: hub.show(); break;
            case TAB_TODO: showTodos(); break;
            case TAB_CONTACTS: showContacts(); break;
            default: showEvents();
        }
    }

    private static int position(int tabId) {
        for (int i = 0; i < ORDER.length; i++) {
            if (ORDER[i] == tabId) return i;
        }
        return -1;
    }

    /**
     * Keys while the panel is open, from LauncherActivity before its own handling (which would
     * start the app search behind the panel). Only the notification Hub uses keys.
     */
    boolean handleKey(KeyEvent event) {
        return !closing && tab == TAB_HUB && hub.handleKey(event);
    }

    /** Back: closes the Hub's reply field first; true if it did. */
    boolean onBack() {
        return !closing && tab == TAB_HUB && hub.onBack();
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        hub.onWindowFocusChanged(hasWindowFocus);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        hub.hide();
    }

    private boolean allowed(String permission) {
        return getContext().checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void askFor(String permission, String why) {
        list.addView(note(why));
        MaterialButton b = new MaterialButton(getContext());
        b.setText(Tr.t("허용하기"));
        b.setOnClickListener(v -> host.requestPermission(permission, this::refresh));
        list.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    // ----- events -----

    /** The month shown in the calendar (its 1st), or -1 for this month; and the chosen day, or -1. */
    private long calMonth = -1, chosenDay = -1;

    private void showEvents() {
        Context c = getContext();
        if (!allowed(Manifest.permission.READ_CALENDAR)) {
            askFor(Manifest.permission.READ_CALENDAR, Tr.t("일정을 보려면 캘린더 읽기 권한이 필요합니다. 일정은 이 화면에만 보여 줍니다."));
            return;
        }
        long now = System.currentTimeMillis();
        MonthCalendarView cal = new MonthCalendarView(c);
        cal.setMonth(calMonth < 0 ? now : calMonth);
        if (chosenDay >= 0) {
            Calendar d = Calendar.getInstance();
            d.setTimeInMillis(chosenDay);
            Calendar m = Calendar.getInstance();
            m.setTimeInMillis(cal.firstDay());
            if (d.get(Calendar.YEAR) == m.get(Calendar.YEAR) && d.get(Calendar.MONTH) == m.get(Calendar.MONTH)) {
                cal.setChosen(d.get(Calendar.DAY_OF_MONTH));
            }
        }
        cal.setDots(monthDots(c, cal.firstDay()));
        cal.setListener(new MonthCalendarView.Listener() {
            @Override
            public void onDayChosen(long day) {
                chosenDay = day;
                refresh();
            }

            @Override
            public void onMonthChanged(long firstDay) {
                calMonth = firstDay;
                chosenDay = -1;
                refresh();
            }
        });
        list.addView(cal, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        long addAt;
        if (chosenDay >= 0) {
            list.addView(header(new SimpleDateFormat(Tr.t("M월 d일 (E)"), Locale.getDefault()).format(new Date(chosenDay))));
            int n = listEvents(c, chosenDay, chosenDay + 24L * 3600_000L, false);
            if (n == 0) list.addView(note(Tr.t("이 날은 일정이 없습니다.")));
            addAt = chosenDay + 9L * 3600_000L;
        } else {
            int n = listEvents(c, now, now + 7L * 24 * 3600_000L, true);
            if (n == 0) list.addView(note(Tr.t("앞으로 7일 동안 일정이 없습니다.")));
            addAt = -1;
        }
        MaterialButton add = new MaterialButton(c, null, R.attr.materialButtonOutlinedStyle);
        add.setText(Tr.t("일정 추가"));
        add.setOnClickListener(v -> {
            Intent insert = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI);
            if (addAt > 0) {
                insert.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, addAt)
                        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, addAt + 3600_000L);
            }
            open(insert);
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = M3.dp(c, 8);
        list.addView(add, alp);
    }

    /** Events from {@code from} to {@code to} as rows (with day headers if {@code byDay}); returns how many. */
    private int listEvents(Context c, long from, long to, boolean byDay) {
        Uri.Builder uri = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri, from);
        ContentUris.appendId(uri, to);
        String[] cols = {CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.DISPLAY_COLOR};
        String lastDay = null;
        int count = 0;
        try (Cursor cur = c.getContentResolver().query(uri.build(), cols, null, null, CalendarContract.Instances.BEGIN + " ASC")) {
            while (cur != null && cur.moveToNext() && count < 60) {
                long begin = cur.getLong(1), end = cur.getLong(2), id = cur.getLong(4);
                boolean allDay = cur.getInt(3) == 1;
                if (byDay) {
                    String day = dayLabel(begin);
                    if (!day.equals(lastDay)) {
                        list.addView(header(day));
                        lastDay = day;
                    }
                }
                String time = allDay ? Tr.t("하루 종일") : new SimpleDateFormat("HH:mm", Locale.KOREA).format(new Date(begin));
                String place = cur.getString(5);
                View row = row(cur.getInt(6), time, cur.getString(0) == null ? Tr.t("일정") : cur.getString(0), place);
                row.setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW,
                        ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)));
                list.addView(row);
                count++;
            }
        } catch (RuntimeException e) {
            list.addView(note(Tr.t("캘린더를 읽지 못했습니다.")));
        }
        return count;
    }

    /**
     * Which days of the month (starting {@code firstDay}) have events, with the calendars' colours.
     * Uses the instances' local Julian days, so all-day and multi-day events land on the right dates.
     */
    private static java.util.Map<Integer, int[]> monthDots(Context c, long firstDay) {
        java.util.Map<Integer, java.util.List<Integer>> colors = new java.util.HashMap<>();
        Calendar m = Calendar.getInstance();
        m.setTimeInMillis(firstDay);
        int days = m.getActualMaximum(Calendar.DAY_OF_MONTH);
        long offset = java.util.TimeZone.getDefault().getOffset(firstDay);
        int firstJulian = (int) Math.floorDiv(firstDay + offset, 86_400_000L) + 2440588;
        Uri.Builder uri = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri, firstDay - 86_400_000L);
        ContentUris.appendId(uri, firstDay + (days + 1) * 86_400_000L);
        String[] cols = {CalendarContract.Instances.START_DAY, CalendarContract.Instances.END_DAY, CalendarContract.Instances.DISPLAY_COLOR};
        try (Cursor cur = c.getContentResolver().query(uri.build(), cols, null, null, null)) {
            int rows = 0;
            while (cur != null && cur.moveToNext() && rows++ < 600) {
                int start = cur.getInt(0), end = cur.getInt(1), color = cur.getInt(2);
                for (int jd = Math.max(start, firstJulian); jd <= Math.min(end, firstJulian + days - 1); jd++) {
                    java.util.List<Integer> l = colors.computeIfAbsent(jd - firstJulian + 1, k -> new java.util.ArrayList<>());
                    if (l.size() < 3 && !l.contains(color)) l.add(color);
                }
            }
        } catch (RuntimeException ignored) {
            // no dots
        }
        java.util.Map<Integer, int[]> out = new java.util.HashMap<>();
        for (java.util.Map.Entry<Integer, java.util.List<Integer>> e : colors.entrySet()) {
            int[] a = new int[e.getValue().size()];
            for (int i = 0; i < a.length; i++) a[i] = e.getValue().get(i);
            out.put(e.getKey(), a);
        }
        return out;
    }

    static String dayLabel(long at) {
        Calendar today = Calendar.getInstance(), then = Calendar.getInstance();
        then.setTimeInMillis(at);
        int diff = (int) Math.round((startOfDay(then) - startOfDay(today)) / (24.0 * 3600_000.0));
        if (diff == 0) return Tr.t("오늘");
        if (diff == 1) return Tr.t("내일");
        return new SimpleDateFormat(Tr.t("M월 d일 (E)"), Locale.getDefault()).format(new Date(at));
    }

    private static long startOfDay(Calendar c) {
        Calendar d = (Calendar) c.clone();
        d.set(Calendar.HOUR_OF_DAY, 0);
        d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0);
        d.set(Calendar.MILLISECOND, 0);
        return d.getTimeInMillis();
    }

    // ----- to-dos -----

    private JSONArray todos() {
        try {
            return new JSONArray(prefs.getString("todos", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void saveTodos(JSONArray array) {
        prefs.edit().putString("todos", array.toString()).apply();
        TodoWidget.refreshAll(getContext());
    }

    private void showTodos() {
        Context c = getContext();
        TextInputLayout box = new TextInputLayout(c, null, R.attr.textInputOutlinedStyle);
        box.setHint(Tr.t("할 일 추가 · Enter"));
        TextInputEditText input = new TextInputEditText(box.getContext());
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        box.addView(input);
        LinearLayout rows = new LinearLayout(c);
        rows.setOrientation(LinearLayout.VERTICAL);
        input.setOnEditorActionListener((v, actionId, ev) -> {
            String text = String.valueOf(input.getText()).trim();
            if (!text.isEmpty()) {
                JSONArray array = todos();
                try {
                    array.put(new JSONObject().put("t", text).put("d", false));
                } catch (JSONException ignored) {
                    // never for plain strings
                }
                saveTodos(array);
                input.setText("");
                showTodoRows(rows);   // the field stays, and so does the cursor: the next one can be typed right away
            }
            return true;
        });
        list.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        list.addView(rows, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        showTodoRows(rows);
    }

    private void showTodoRows(LinearLayout rows) {
        Context c = getContext();
        rows.removeAllViews();
        JSONArray array = todos();
        boolean anyDone = false;
        for (int i = 0; i < array.length(); i++) {
            JSONObject o = array.optJSONObject(i);
            if (o == null) continue;
            int index = i;
            boolean done = o.optBoolean("d");
            anyDone |= done;
            CheckBox check = new CheckBox(c);
            check.setText(o.optString("t"));
            check.setChecked(done);
            check.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            check.setTextColor(M3.color(c, done ? R.attr.colorOnSurfaceVariant : R.attr.colorOnSurface));
            check.setPaintFlags(done ? check.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG : check.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            check.setOnCheckedChangeListener((b, on) -> {
                JSONArray a = todos();
                JSONObject item = a.optJSONObject(index);
                if (item != null) {
                    try {
                        item.put("d", on);
                    } catch (JSONException ignored) {
                        // never
                    }
                    saveTodos(a);
                }
                showTodoRows(rows);
            });
            check.setOnLongClickListener(v -> {
                JSONArray a = todos();
                a.remove(index);
                saveTodos(a);
                showTodoRows(rows);
                return true;
            });
            rows.addView(check);
        }
        if (array.length() == 0) rows.addView(note(Tr.t("할 일이 없습니다. 위에 적고 Enter를 누르세요. 길게 누르면 지웁니다.")));
        if (anyDone) {
            MaterialButton clear = new MaterialButton(c, null, R.attr.borderlessButtonStyle);
            clear.setText(Tr.t("완료한 일 지우기"));
            clear.setOnClickListener(v -> {
                JSONArray a = todos(), keep = new JSONArray();
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.optJSONObject(i);
                    if (o != null && !o.optBoolean("d")) keep.put(o);
                }
                saveTodos(keep);
                showTodoRows(rows);
            });
            rows.addView(clear);
        }
    }

    // ----- contacts -----

    private void showContacts() {
        Context c = getContext();
        if (!allowed(Manifest.permission.READ_CONTACTS)) {
            askFor(Manifest.permission.READ_CONTACTS, Tr.t("즐겨찾는 연락처를 보려면 연락처 읽기 권한이 필요합니다. 이 화면에만 보여 줍니다."));
            return;
        }
        String[] cols = {ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.HAS_PHONE_NUMBER};
        int count = 0;
        try (Cursor cur = c.getContentResolver().query(ContactsContract.Contacts.CONTENT_URI, cols,
                ContactsContract.Contacts.STARRED + "=1", null, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY + " ASC")) {
            while (cur != null && cur.moveToNext()) {
                long id = cur.getLong(0);
                String name = cur.getString(1) == null ? Tr.t("이름 없음") : cur.getString(1);
                Uri lookup = ContactsContract.Contacts.getLookupUri(id, cur.getString(2));
                String phone = cur.getInt(3) > 0 ? firstPhone(c, id) : null;
                list.addView(contactRow(name, phone, lookup));
                count++;
            }
        } catch (RuntimeException e) {
            list.addView(note(Tr.t("연락처를 읽지 못했습니다.")));
        }
        if (count == 0) {
            list.addView(note(Tr.t("즐겨찾기(별표)한 연락처가 없습니다. 연락처 앱에서 별표를 누르면 여기에 나옵니다.")));
            MaterialButton open = new MaterialButton(c, null, R.attr.materialButtonOutlinedStyle);
            open.setText(Tr.t("연락처 열기"));
            open.setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)));
            list.addView(open, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private static String firstPhone(Context c, long contactId) {
        try (Cursor p = c.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[] {ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?", new String[] {String.valueOf(contactId)},
                ContactsContract.CommonDataKinds.Phone.IS_PRIMARY + " DESC")) {
            return p != null && p.moveToFirst() ? p.getString(0) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private View contactRow(String name, String phone, Uri lookup) {
        Context c = getContext();
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(M3.dp(c, 4), M3.dp(c, 6), 0, M3.dp(c, 6));
        TextView badge = M3.letterBadge(c, name.substring(0, 1));
        row.addView(badge);
        TextView text = M3.textView(c, name, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface);
        text.setPadding(M3.dp(c, 12), 0, 0, 0);
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (phone != null) {
            row.addView(iconButton(io.github.moooooomin.key2.common.R.drawable.ic_m3_sms, Tr.t("문자"),
                    v -> open(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(phone))))));
            row.addView(iconButton(io.github.moooooomin.key2.common.R.drawable.ic_m3_call, Tr.t("전화"),
                    v -> open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone))))));
        }
        TypedValue ripple = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);
        row.setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW, lookup)));
        return row;
    }

    private ImageButton iconButton(int icon, String description, View.OnClickListener click) {
        Context c = getContext();
        ImageButton b = new ImageButton(c);
        b.setImageResource(icon);
        b.setImageTintList(android.content.res.ColorStateList.valueOf(M3.color(c, R.attr.colorPrimary)));
        TypedValue ripple = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        b.setBackgroundResource(ripple.resourceId);
        b.setContentDescription(description);
        b.setOnClickListener(click);
        b.setLayoutParams(new LinearLayout.LayoutParams(M3.dp(c, 44), M3.dp(c, 44)));
        return b;
    }

    // ----- pieces -----

    private TextView header(String text) {
        TextView t = M3.textView(getContext(), text, R.attr.textAppearanceLabelLarge, R.attr.colorPrimary);
        t.setPadding(M3.dp(getContext(), 4), M3.dp(getContext(), 14), 0, M3.dp(getContext(), 4));
        return t;
    }

    private TextView note(String text) {
        TextView t = M3.textView(getContext(), text, R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
        t.setPadding(M3.dp(getContext(), 4), M3.dp(getContext(), 12), M3.dp(getContext(), 4), M3.dp(getContext(), 8));
        return t;
    }

    private View row(int color, String time, String title, String place) {
        Context c = getContext();
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(M3.dp(c, 4), M3.dp(c, 8), M3.dp(c, 4), M3.dp(c, 8));
        View bar = new View(c);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(M3.dp(c, 2));
        g.setColor(color != 0 ? color | 0xFF000000 : M3.color(c, R.attr.colorPrimary));
        bar.setBackground(g);
        row.addView(bar, new LinearLayout.LayoutParams(M3.dp(c, 4), M3.dp(c, 36)));
        TextView when = M3.textView(c, time, R.attr.textAppearanceLabelLarge, R.attr.colorOnSurfaceVariant);
        when.setPadding(M3.dp(c, 12), 0, M3.dp(c, 8), 0);
        when.setMinWidth(M3.dp(c, 76));
        row.addView(when);
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(M3.textView(c, title, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface));
        if (place != null && !place.isEmpty()) texts.addView(M3.textView(c, place, R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant));
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TypedValue ripple = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);
        return row;
    }

    private void open(Intent intent) {
        try {
            getContext().startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(getContext(), Tr.t("열 수 있는 앱이 없습니다"), Toast.LENGTH_SHORT).show();
        }
    }
}
