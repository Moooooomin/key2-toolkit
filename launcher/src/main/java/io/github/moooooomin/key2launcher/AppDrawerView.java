package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.LinearLayout;

import io.github.moooooomin.key2.common.search.HangulSearch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Full-screen app drawer with a search box on top.
 * Typing on the home screen opens it with the typed text; Enter launches the first result.
 */
public final class AppDrawerView extends LinearLayout {

    /** Drawer events handled by the activity. */
    public interface Callbacks {
        void onLaunch(AppRepository.App app, View source);
        void onLongPress(AppRepository.App app, View source);
        void onClose();
    }

    private final AppRepository repository;
    private final EditText search;
    private final GridView grid;
    private final AppGridAdapter adapter;
    private Callbacks callbacks;

    public AppDrawerView(Context context, AppRepository repository, int columns) {
        super(context);
        this.repository = repository;
        setOrientation(VERTICAL);
        setBackgroundColor(0xEB101114);
        setClickable(true);
        int pad = dp(12);
        setPadding(pad, pad, pad, 0);

        search = new EditText(context);
        search.setHint(R.string.search_hint);
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(0x99FFFFFF);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setOnEditorActionListener((v, actionId, event) -> onSearchAction(actionId, event));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { filter(s.toString()); }
        });
        addView(search, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        grid = new GridView(context);
        grid.setNumColumns(columns);
        grid.setVerticalSpacing(dp(8));
        grid.setClipToPadding(false);
        grid.setPadding(0, dp(8), 0, dp(24));
        adapter = new AppGridAdapter(context, repository);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> {
            if (callbacks != null) callbacks.onLaunch(adapter.getItem(position), view);
        });
        grid.setOnItemLongClickListener((parent, view, position, id) -> {
            if (callbacks != null) callbacks.onLongPress(adapter.getItem(position), view);
            return true;
        });
        addView(grid, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        setVisibility(GONE);
    }

    /** Enter (or the IME "go" action) launches the first result. */
    private boolean onSearchAction(int actionId, KeyEvent event) {
        boolean enter = actionId == EditorInfo.IME_ACTION_GO
                || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN);
        if (enter && adapter.getCount() > 0 && callbacks != null) {
            callbacks.onLaunch(adapter.getItem(0), grid.getChildAt(0));
            return true;
        }
        return false;
    }

    public void setCallbacks(Callbacks callbacks) {
        this.callbacks = callbacks;
    }

    public boolean isOpen() {
        return getVisibility() == VISIBLE;
    }

    /** Opens the drawer; {@code initialQuery} may be empty. */
    public void open(String initialQuery) {
        setVisibility(VISIBLE);
        search.setText(initialQuery == null ? "" : initialQuery);
        search.setSelection(search.getText().length());
        filter(search.getText().toString());
        grid.setSelection(0);
        if (initialQuery != null && !initialQuery.isEmpty()) {
            search.requestFocus();
        }
    }

    public void close() {
        if (!isOpen()) {
            return;
        }
        InputMethodManager imm = getContext().getSystemService(InputMethodManager.class);
        imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
        search.setText("");
        search.clearFocus();
        setVisibility(GONE);
        if (callbacks != null) callbacks.onClose();
    }

    public void refresh() {
        filter(search.getText().toString());
    }

    private void filter(String query) {
        List<AppRepository.App> all = repository.all();
        if (HangulSearch.normalize(query).isEmpty()) {
            adapter.setItems(all);
            return;
        }
        List<Object[]> scored = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            int score = HangulSearch.score(all.get(i).label, query);
            if (score != HangulSearch.NO_MATCH) {
                scored.add(new Object[] {score, i, all.get(i)});
            }
        }
        // Better score first; ties keep the alphabetical order of the full list.
        Collections.sort(scored, (a, b) -> {
            int c = Integer.compare((int) a[0], (int) b[0]);
            return c != 0 ? c : Integer.compare((int) a[1], (int) b[1]);
        });
        List<AppRepository.App> result = new ArrayList<>(scored.size());
        for (Object[] row : scored) {
            result.add((AppRepository.App) row[2]);
        }
        adapter.setItems(result);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
