package io.github.moooooomin.key2launcher;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipDrawable;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.Tr;

/**
 * Change an app's name and icon (the "편집" target that appears while dragging an icon). The icon
 * can come from any installed icon pack or be another app's icon; "원래대로" undoes both.
 */
final class AppEditDialog {

    interface Icons {
        Drawable iconFor(AppRepository.App app);
    }

    private AppEditDialog() {
    }

    static void show(Activity activity, AppRepository repository, AppRepository.App app, Icons icons, Runnable onChanged) {
        AppOverrides overrides = new AppOverrides(activity);
        String component = app.component.flattenToString();
        String[] spec = {overrides.icon(component)};

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(M3.dp(activity, 24), M3.dp(activity, 8), M3.dp(activity, 24), 0);
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView preview = new ImageView(activity);
        preview.setImageDrawable(icons.iconFor(app));
        top.addView(preview, new LinearLayout.LayoutParams(M3.dp(activity, 64), M3.dp(activity, 64)));
        MaterialButton change = new MaterialButton(activity, null, R.attr.materialButtonOutlinedStyle);
        change.setText(Tr.t("아이콘 바꾸기"));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMarginStart(M3.dp(activity, 16));
        top.addView(change, clp);
        box.addView(top);

        TextInputLayout nameBox = new TextInputLayout(activity, null, R.attr.textInputOutlinedStyle);
        nameBox.setHint(Tr.t("이름"));
        nameBox.setHelperText(Tr.t("원래 이름: ") + app.originalLabel);
        TextInputEditText name = new TextInputEditText(nameBox.getContext());
        name.setSingleLine(true);
        name.setText(app.label);
        nameBox.addView(name);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = M3.dp(activity, 16);
        box.addView(nameBox, nlp);

        change.setOnClickListener(v -> pickIcon(activity, repository, chosen -> {
            spec[0] = chosen;
            Drawable d = chosen == null ? null : iconFromSpec(activity, repository, chosen);
            preview.setImageDrawable(d != null ? d : repository.icon(app));
        }));

        new MaterialAlertDialogBuilder(activity)
                .setTitle(Tr.t("앱 편집"))
                .setView(box)
                .setPositiveButton(Tr.t("저장"), (d, w) -> {
                    String label = String.valueOf(name.getText()).trim();
                    overrides.setLabel(component, label.equals(app.originalLabel) ? null : label);
                    overrides.setIcon(component, spec[0]);
                    repository.reload();
                    onChanged.run();
                })
                .setNeutralButton(Tr.t("원래대로"), (d, w) -> {
                    overrides.clear(component);
                    repository.reload();
                    onChanged.run();
                })
                .setNegativeButton(Tr.t("취소"), null)
                .show();
    }

    private static Drawable iconFromSpec(Activity activity, AppRepository repository, String spec) {
        if (spec.startsWith("pack:")) {
            int slash = spec.indexOf('/');
            return IconPack.single(activity, spec.substring(5, slash), spec.substring(slash + 1));
        }
        AppRepository.App other = repository.find(spec.substring(4));
        return other == null ? null : repository.icon(other);
    }

    /** Bottom sheet: icon packs and "다른 앱 아이콘" as chips, a search box, and a grid of icons. */
    private static void pickIcon(Activity activity, AppRepository repository, Consumer<String> chosen) {
        BottomSheetDialog sheet = new BottomSheetDialog(activity);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(M3.dp(activity, 16), M3.dp(activity, 8), M3.dp(activity, 16), M3.dp(activity, 16));
        TextView title = M3.textView(activity, Tr.t("아이콘 고르기"), R.attr.textAppearanceTitleLarge, R.attr.colorOnSurface);
        box.addView(title);

        Map<String, String> packs = IconPack.installed(activity);
        List<String> sources = new ArrayList<>(packs.keySet());
        sources.add("");   // other apps' icons
        ChipGroup chips = new ChipGroup(activity);
        chips.setSingleSelection(true);
        chips.setSelectionRequired(true);
        TextInputLayout searchBox = new TextInputLayout(activity, null, R.attr.textInputOutlinedStyle);
        searchBox.setHint(Tr.t("찾기"));
        TextInputEditText search = new TextInputEditText(searchBox.getContext());
        search.setSingleLine(true);
        searchBox.addView(search);
        RecyclerView grid = new RecyclerView(activity);
        grid.setLayoutManager(new GridLayoutManager(activity, 5));
        IconAdapter adapter = new IconAdapter(activity, repository, spec -> {
            sheet.dismiss();
            chosen.accept(spec);
        });
        grid.setAdapter(adapter);

        for (int i = 0; i < sources.size(); i++) {
            String src = sources.get(i);
            Chip chip = new Chip(activity);
            chip.setChipDrawable(ChipDrawable.createFromAttributes(activity, null, 0,
                    com.google.android.material.R.style.Widget_Material3_Chip_Filter));
            chip.setText(src.isEmpty() ? Tr.t("다른 앱 아이콘") : packs.get(src));
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            chip.setOnCheckedChangeListener((b, on) -> {
                if (on) adapter.setSource(src, String.valueOf(search.getText()));
            });
            chips.addView(chip);
            if (i == 0) chip.setChecked(true);
        }
        MaterialButton reset = new MaterialButton(activity, null, R.attr.borderlessButtonStyle);
        reset.setText(Tr.t("기본 아이콘으로"));
        reset.setOnClickListener(v -> {
            sheet.dismiss();
            chosen.accept(null);
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { adapter.filter(s.toString()); }
        });
        box.addView(chips);
        if (packs.isEmpty()) {
            box.addView(M3.textView(activity, Tr.t("설치된 아이콘 팩이 없어 다른 앱의 아이콘만 고를 수 있습니다."),
                    R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant));
        }
        box.addView(searchBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(activity, 360)));
        box.addView(reset);
        sheet.setContentView(box);
        sheet.getBehavior().setPeekHeight(activity.getResources().getDisplayMetrics().heightPixels * 3 / 4);
        sheet.show();
    }

    /** Icons of one source: a pack's drawables (by name) or every app's own icon. */
    private static final class IconAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final Activity activity;
        private final AppRepository repository;
        private final Consumer<String> pick;
        private IconPack pack;
        private List<String> all = new ArrayList<>();
        private List<String> shown = new ArrayList<>();

        IconAdapter(Activity activity, AppRepository repository, Consumer<String> pick) {
            this.activity = activity;
            this.repository = repository;
            this.pick = pick;
        }

        void setSource(String packPackage, String query) {
            all = new ArrayList<>();
            if (packPackage.isEmpty()) {
                pack = null;
                for (AppRepository.App a : repository.all()) all.add(a.component.flattenToString());
            } else {
                pack = IconPack.load(activity, packPackage);
                if (pack != null) all.addAll(pack.allIcons(activity));
            }
            filter(query);
        }

        void filter(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            shown = new ArrayList<>();
            for (String key : all) {
                String name = pack != null ? key : labelOf(key);
                if (q.isEmpty() || name.toLowerCase(Locale.ROOT).contains(q)) shown.add(key);
            }
            notifyDataSetChanged();
        }

        private String labelOf(String component) {
            AppRepository.App a = repository.find(component);
            return a == null ? component : a.label;
        }

        @Override public int getItemCount() { return shown.size(); }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            ImageView iv = new ImageView(activity);
            int pad = M3.dp(activity, 8);
            iv.setPadding(pad, pad, pad, pad);
            iv.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(activity, 64)));
            android.util.TypedValue ripple = new android.util.TypedValue();
            activity.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
            iv.setBackgroundResource(ripple.resourceId);
            return new RecyclerView.ViewHolder(iv) { };
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            String key = shown.get(position);
            ImageView iv = (ImageView) holder.itemView;
            if (pack != null) {
                iv.setImageDrawable(pack.byName(key));
                iv.setContentDescription(key);
                iv.setOnClickListener(v -> pick.accept("pack:" + pack.packageName + "/" + key));
            } else {
                AppRepository.App a = repository.find(key);
                iv.setImageDrawable(a == null ? null : repository.icon(a));
                iv.setContentDescription(a == null ? key : a.label);
                iv.setOnClickListener(v -> pick.accept("app:" + key));
            }
        }
    }
}
