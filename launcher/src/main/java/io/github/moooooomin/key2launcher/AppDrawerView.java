package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.shape.ShapeAppearanceModel;

import io.github.moooooomin.key2.common.search.HangulSearch;
import io.github.moooooomin.key2.common.search.IndexKeys;
import io.github.moooooomin.key2.common.ui.M3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import io.github.moooooomin.key2.common.Tr;

/**
 * App drawer as a Material 3 sheet: drag handle, pill search bar, "frequently used" row, all apps,
 * and a ㄱ..ㅎ / A..Z fast scroller. Typing on the home screen opens it with the typed text; Enter
 * launches the first result. Long-pressing an app starts dragging it out to the home screen.
 */
public final class AppDrawerView extends FrameLayout {

    /** Drawer events handled by the activity. */
    public interface Callbacks {
        void onLaunch(AppRepository.App app, View source);
        void onStartDrag(AppRepository.App app, AppCell cell);
        void onOpenSettings();
        /** The drawer starts to open. */
        void onOpen();
        /** The drawer starts to close, or is gone at once. */
        void onClose();
    }

    /** What the drawer needs from the launcher. */
    public interface Source {
        List<AppRepository.App> visibleApps();
        List<AppRepository.App> frequentApps(int max);
        Drawable iconFor(AppRepository.App app);
        boolean showLabels();
        float iconScale();
        boolean showSections();
        boolean hasDot(AppRepository.App app);
        /** Notifications for an app (0 = none), for number badges. */
        int dotCount(AppRepository.App app);
    }

    private static final PathInterpolator EMPHASIZED_DECELERATE = new PathInterpolator(0.05f, 0.7f, 0.1f, 1f);
    private static final PathInterpolator EMPHASIZED_ACCELERATE = new PathInterpolator(0.3f, 0f, 0.8f, 0.15f);
    private static final int TYPE_HEADER = 0, TYPE_APP = 1, TYPE_SECTION = 2, TYPE_HIT = 3;

    private static final class Row {
        final int type;
        final String text;
        final AppRepository.App app;
        final DrawerSearch.Hit hit;

        Row(int type, String text, AppRepository.App app) {
            this.type = type;
            this.text = text;
            this.app = app;
            this.hit = null;
        }

        Row(DrawerSearch.Hit hit) {
            this.type = TYPE_HIT;
            this.text = null;
            this.app = null;
            this.hit = hit;
        }
    }

    private final Source source;
    private final MaterialCardView sheet;
    private final EditText search;
    private final RecyclerView list;
    private final GridLayoutManager layout;
    private final DrawerAdapter adapter = new DrawerAdapter();
    private final IndexBar indexBar;
    private final TextView bubble;
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Integer> keyPositions = new HashMap<>();
    private int columns;
    private final DrawerSearch more;
    private Callbacks callbacks;
    private boolean open;

    public AppDrawerView(Context context, Source source, int columns) {
        super(context);
        this.source = source;
        this.columns = columns;
        more = new DrawerSearch(context);
        setClickable(true);
        setBackgroundColor(0x66000000); // scrim over the home screen

        sheet = new MaterialCardView(context);
        sheet.setCardElevation(0);
        sheet.setStrokeWidth(0);
        int surface = M3.color(context, R.attr.colorSurfaceContainer);
        sheet.setCardBackgroundColor((surface & 0x00FFFFFF) | 0xF5000000);
        float radius = M3.dp(context, 28);
        sheet.setShapeAppearanceModel(ShapeAppearanceModel.builder()
                .setTopLeftCornerSize(radius).setTopRightCornerSize(radius).build());
        LayoutParams sheetLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        sheetLp.topMargin = M3.dp(context, 32);
        addView(sheet, sheetLp);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(M3.dp(context, 12), 0, M3.dp(context, 4), 0);
        sheet.addView(content);

        MaterialCardView handle = new MaterialCardView(context);
        handle.setCardElevation(0);
        handle.setStrokeWidth(0);
        handle.setRadius(M3.dp(context, 2));
        handle.setCardBackgroundColor((M3.color(context, R.attr.colorOnSurfaceVariant) & 0x00FFFFFF) | 0x66000000);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(M3.dp(context, 32), M3.dp(context, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.topMargin = M3.dp(context, 16);
        hlp.bottomMargin = M3.dp(context, 12);
        content.addView(handle, hlp);

        // Pill search bar (Material 3 search bar).
        MaterialCardView bar = new MaterialCardView(context);
        bar.setCardElevation(0);
        bar.setStrokeWidth(0);
        bar.setRadius(M3.dp(context, 28));
        bar.setCardBackgroundColor(M3.color(context, R.attr.colorSurfaceContainerHighest));
        LinearLayout barRow = new LinearLayout(context);
        barRow.setGravity(Gravity.CENTER_VERTICAL);
        barRow.setPadding(M3.dp(context, 16), 0, M3.dp(context, 4), 0);
        ImageView searchIcon = new ImageView(context);
        searchIcon.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_search);
        searchIcon.setImageTintList(ColorStateList.valueOf(M3.color(context, R.attr.colorOnSurfaceVariant)));
        barRow.addView(searchIcon, new LinearLayout.LayoutParams(M3.dp(context, 24), M3.dp(context, 24)));
        search = new EditText(context);
        search.setBackground(null);
        search.setHint(io.github.moooooomin.key2launcher.R.string.search_hint);
        search.setSingleLine(true);
        M3.text(search, R.attr.textAppearanceBodyLarge);
        search.setTextColor(M3.color(context, R.attr.colorOnSurface));
        search.setHintTextColor(M3.color(context, R.attr.colorOnSurfaceVariant));
        search.setPadding(M3.dp(context, 12), 0, M3.dp(context, 8), 0);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setOnEditorActionListener((v, actionId, event) -> onSearchAction(actionId, event));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { if (open) filter(s.toString()); }
        });
        barRow.addView(search, new LinearLayout.LayoutParams(0, M3.dp(context, 56), 1f));
        ImageButton settings = new ImageButton(context);
        settings.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_settings);
        settings.setImageTintList(ColorStateList.valueOf(M3.color(context, R.attr.colorOnSurfaceVariant)));
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        settings.setBackgroundResource(ripple.resourceId);
        settings.setContentDescription(Tr.t("런처 설정"));
        settings.setOnClickListener(v -> {
            if (callbacks != null) callbacks.onOpenSettings();
        });
        barRow.addView(settings, new LinearLayout.LayoutParams(M3.dp(context, 48), M3.dp(context, 48)));
        bar.addView(barRow);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(context, 56));
        barLp.rightMargin = M3.dp(context, 8);
        content.addView(bar, barLp);

        FrameLayout body = new FrameLayout(context);
        list = new RecyclerView(context);
        layout = new GridLayoutManager(context, columns);
        layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return rows.get(position).type == TYPE_APP ? 1 : AppDrawerView.this.columns;
            }
        });
        list.setLayoutManager(layout);
        list.setAdapter(adapter);
        list.setClipToPadding(false);
        list.setPadding(0, 0, M3.dp(context, 22), M3.dp(context, 24));
        list.setItemAnimator(null);
        body.addView(list, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        indexBar = new IndexBar(context);
        indexBar.setPadding(0, M3.dp(context, 12), 0, M3.dp(context, 28));
        body.addView(indexBar, new LayoutParams(M3.dp(context, 22), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END));

        bubble = new TextView(context);
        bubble.setGravity(Gravity.CENTER);
        bubble.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        bubble.setTextColor(M3.color(context, R.attr.colorOnPrimaryContainer));
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(M3.color(context, R.attr.colorPrimaryContainer));
        bubble.setBackground(circle);
        bubble.setVisibility(GONE);
        LayoutParams blp = new LayoutParams(M3.dp(context, 64), M3.dp(context, 64), Gravity.END | Gravity.TOP);
        blp.rightMargin = M3.dp(context, 40);
        body.addView(bubble, blp);

        indexBar.setListener(new IndexBar.Listener() {
            @Override
            public void onIndex(String key, float y) {
                Integer pos = keyPositions.get(key);
                if (pos != null) {
                    layout.scrollToPositionWithOffset(pos, 0);
                }
                bubble.animate().cancel();
                bubble.setAlpha(1f);
                bubble.setText(key);
                bubble.setVisibility(VISIBLE);
                bubble.setTranslationY(Math.max(0, y - M3.dp(getContext(), 32)));
            }

            @Override
            public void onRelease() {
                bubble.animate().alpha(0f).setDuration(200).withEndAction(() -> {
                    bubble.setVisibility(GONE);
                    bubble.setAlpha(1f);
                }).start();
            }
        });
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        bodyLp.topMargin = M3.dp(context, 4);
        content.addView(body, bodyLp);
        setVisibility(GONE);
    }

    public void setCallbacks(Callbacks callbacks) {
        this.callbacks = callbacks;
    }

    public void setColumns(int columns) {
        if (columns != this.columns) {
            this.columns = columns;
            layout.setSpanCount(columns);
            refresh();
        }
    }

    /** Insets for the status bar (top) and navigation area (bottom). */
    public void setInsets(int top, int bottom) {
        LayoutParams lp = (LayoutParams) sheet.getLayoutParams();
        lp.topMargin = top + M3.dp(getContext(), 12);
        sheet.setLayoutParams(lp);
        list.setPadding(0, 0, M3.dp(getContext(), 22), bottom + M3.dp(getContext(), 24));
    }

    public boolean isOpen() {
        return open;
    }

    /** Enter (or the IME "go" action) launches the first result. */
    private boolean onSearchAction(int actionId, KeyEvent event) {
        boolean enter = actionId == EditorInfo.IME_ACTION_GO
                || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN);
        if (!enter || callbacks == null) {
            return false;
        }
        for (Row row : rows) {
            if (row.type == TYPE_APP) {
                callbacks.onLaunch(row.app, null);
                return true;
            }
            if (row.type == TYPE_HIT) {
                run(row.hit);
                return true;
            }
        }
        return false;
    }

    private void run(DrawerSearch.Hit hit) {
        close();
        hit.run.run();
    }

    /** Opens the drawer; {@code initialQuery} may be empty. {@code focusSearch} puts the cursor in the search bar. */
    public void open(String initialQuery, boolean focusSearch) {
        if (!open) {
            open = true;
            more.prepare(() -> {
                if (open && search.length() > 0) refresh();   // the contacts are here now
            });
            if (callbacks != null) callbacks.onOpen();
            setVisibility(VISIBLE);
            setAlpha(0f);
            sheet.setTranslationY(getHeight() > 0 ? getHeight() * 0.35f : M3.dp(getContext(), 240));
            animate().alpha(1f).setDuration(220).start();
            sheet.animate().translationY(0).setInterpolator(EMPHASIZED_DECELERATE).setDuration(380).start();
        }
        search.setText(initialQuery == null ? "" : initialQuery);   // lists the apps (afterTextChanged)
        search.setSelection(search.getText().length());
        layout.scrollToPositionWithOffset(0, 0);
        if (focusSearch || (initialQuery != null && !initialQuery.isEmpty())) {
            search.requestFocus();
        }
    }

    public void close() {
        if (!open) {
            return;
        }
        open = false;
        hideKeyboard();
        animate().alpha(0f).setDuration(180).start();
        sheet.animate().translationY(getHeight() * 0.35f).setInterpolator(EMPHASIZED_ACCELERATE).setDuration(200)
                .withEndAction(() -> {
                    if (!open) {
                        setVisibility(GONE);
                        search.setText("");
                    }
                }).start();
        if (callbacks != null) callbacks.onClose();
    }

    /** Closes at once (when an app is dragged out, so the home screen can take the drop). */
    public void hideNow() {
        open = false;
        hideKeyboard();
        animate().cancel();
        sheet.animate().cancel();
        setVisibility(GONE);
        search.setText("");
        if (callbacks != null) callbacks.onClose();
    }

    private void hideKeyboard() {
        InputMethodManager imm = getContext().getSystemService(InputMethodManager.class);
        imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
        search.clearFocus();
    }

    /** Lists the apps again; while closed there is nothing to do, opening lists them anyway. */
    public void refresh() {
        if (open) filter(search.getText().toString());
    }

    public void refreshDots() {
        if (open) adapter.notifyItemRangeChanged(0, rows.size());
    }

    private void filter(String query) {
        List<AppRepository.App> all = source.visibleApps();
        rows.clear();
        keyPositions.clear();
        List<String> keys = new ArrayList<>();
        if (HangulSearch.normalize(query).isEmpty()) {
            List<AppRepository.App> frequent = source.frequentApps(columns);
            if (!frequent.isEmpty()) {
                rows.add(new Row(TYPE_HEADER, Tr.t("자주 쓰는 앱"), null));
                for (AppRepository.App app : frequent) {
                    rows.add(new Row(TYPE_APP, null, app));
                }
            }
            boolean sections = source.showSections();
            if (!sections) {
                rows.add(new Row(TYPE_HEADER, Tr.t("모든 앱"), null));
            }
            for (AppRepository.App app : all) {
                String key = IndexKeys.of(app.label);
                if (!keyPositions.containsKey(key)) {
                    keyPositions.put(key, rows.size());
                    keys.add(key);
                    if (sections) {
                        rows.add(new Row(TYPE_SECTION, key, null));   // "ㄱ" with its apps below
                    }
                }
                rows.add(new Row(TYPE_APP, null, app));
            }
            Collections.sort(keys, (a, b) -> Integer.compare(IndexKeys.rank(a), IndexKeys.rank(b)));
            indexBar.setVisibility(VISIBLE);
        } else {
            List<Object[]> scored = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) {
                int score = HangulSearch.score(all.get(i).label, query);   // lower is better
                if (!all.get(i).label.equals(all.get(i).originalLabel)) {
                    int original = HangulSearch.score(all.get(i).originalLabel, query);   // a renamed app is found by its own name too
                    if (score == HangulSearch.NO_MATCH || (original != HangulSearch.NO_MATCH && original < score)) score = original;
                }
                if (score != HangulSearch.NO_MATCH) {
                    scored.add(new Object[] {score, i, all.get(i)});
                }
            }
            // Better score first; ties keep the alphabetical order of the full list.
            Collections.sort(scored, (a, b) -> {
                int c = Integer.compare((int) a[0], (int) b[0]);
                return c != 0 ? c : Integer.compare((int) a[1], (int) b[1]);
            });
            rows.add(new Row(TYPE_HEADER, scored.isEmpty() ? "'" + query + Tr.t("'와(과) 일치하는 앱이 없습니다")
                    : Tr.t("검색 결과 ") + scored.size() + Tr.t("개 · Enter로 첫 번째 앱 실행"), null));
            DrawerSearch.Hit sum = more.sum(query.trim());
            if (sum != null) rows.add(0, new Row(sum));
            for (Object[] row : scored) {
                rows.add(new Row(TYPE_APP, null, (AppRepository.App) row[2]));
            }
            for (DrawerSearch.Hit hit : more.more(query.trim())) rows.add(new Row(hit));
            indexBar.setVisibility(GONE);
        }
        indexBar.setKeys(keys);
        adapter.notifyDataSetChanged();
    }

    /** Icon, title and a line under it: a contact, a settings page, a sum or the web search. */
    private static RecyclerView.ViewHolder hitHolder(Context c) {
        LinearLayout line = new LinearLayout(c);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(M3.dp(c, 12), M3.dp(c, 9), M3.dp(c, 12), M3.dp(c, 9));
        TypedValue ripple = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        line.setBackgroundResource(ripple.resourceId);
        ImageView icon = new ImageView(c);
        icon.setImageTintList(ColorStateList.valueOf(M3.color(c, R.attr.colorOnSurfaceVariant)));
        line.addView(icon, new LinearLayout.LayoutParams(M3.dp(c, 24), M3.dp(c, 24)));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(M3.dp(c, 16), 0, 0, 0);
        TextView title = M3.textView(c, "", R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(title);
        texts.addView(M3.textView(c, "", R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant));
        line.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        line.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return new RecyclerView.ViewHolder(line) { };
    }

    private final class DrawerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            Context c = parent.getContext();
            if (viewType == TYPE_SECTION) {
                LinearLayout line = new LinearLayout(c);
                line.setGravity(Gravity.CENTER_VERTICAL);
                line.setPadding(M3.dp(c, 8), M3.dp(c, 14), M3.dp(c, 8), M3.dp(c, 2));
                TextView letter = M3.textView(c, "", R.attr.textAppearanceTitleMedium, R.attr.colorPrimary);
                line.addView(letter);
                View rule = new View(c);
                rule.setBackgroundColor(M3.color(c, R.attr.colorOutlineVariant));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, M3.dp(c, 1), 1f);
                rlp.leftMargin = M3.dp(c, 12);
                line.addView(rule, rlp);
                line.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerView.ViewHolder(line) { };
            }
            if (viewType == TYPE_HEADER) {
                TextView header = M3.textView(c, "", R.attr.textAppearanceLabelLarge, R.attr.colorOnSurfaceVariant);
                header.setPadding(M3.dp(c, 8), M3.dp(c, 16), 0, M3.dp(c, 4));
                header.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerView.ViewHolder(header) { };
            }
            if (viewType == TYPE_HIT) return hitHolder(c);
            AppCell cell = new AppCell(c, Math.round(M3.dp(c, 52) * source.iconScale()), false);
            cell.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            TypedValue ripple = new TypedValue();
            c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
            cell.setBackgroundResource(ripple.resourceId);
            cell.setOnClickListener(v -> {
                if (callbacks != null && cell.app() != null) callbacks.onLaunch(cell.app(), v);
            });
            cell.setOnLongClickListener(v -> {
                if (callbacks != null && cell.app() != null) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    callbacks.onStartDrag(cell.app(), cell);
                }
                return true;
            });
            return new RecyclerView.ViewHolder(cell) { };
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            Row row = rows.get(position);
            if (row.type == TYPE_HEADER) {
                ((TextView) holder.itemView).setText(row.text);
            } else if (row.type == TYPE_SECTION) {
                ((TextView) ((LinearLayout) holder.itemView).getChildAt(0)).setText(row.text);
            } else if (row.type == TYPE_HIT) {
                LinearLayout line = (LinearLayout) holder.itemView;
                ((ImageView) line.getChildAt(0)).setImageResource(row.hit.icon);
                LinearLayout texts = (LinearLayout) line.getChildAt(1);
                ((TextView) texts.getChildAt(0)).setText(row.hit.title);
                TextView detail = (TextView) texts.getChildAt(1);
                detail.setText(row.hit.detail);
                detail.setVisibility(row.hit.detail == null ? GONE : VISIBLE);
                line.setOnClickListener(v -> run(row.hit));
            } else {
                AppCell cell = (AppCell) holder.itemView;
                cell.bind(row.app, source.iconFor(row.app), source.showLabels());
                cell.setBadge(source.dotCount(row.app));
            }
        }
    }
}
