package io.github.moooooomin.key2launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.InputStream;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Icon packs in the common launcher format (ADW / Nova / Apex): {@code appfilter.xml} maps
 * activities to drawables; apps the pack doesn't cover get the pack's back/mask/front layers.
 */
final class IconPack {

    private static final String[] PACK_ACTIONS = {"org.adw.launcher.THEMES", "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME", "com.gau.go.launcherex.theme", "org.adw.launcher.icons.ACTION_PICK_ICON"};

    final String packageName;
    private final Resources res;
    private final Map<String, String> map = new HashMap<>();
    private final List<String> backs = new ArrayList<>();
    private String mask, front;
    private float scale = 1f;
    private final Map<String, Drawable> cache = new HashMap<>();

    /** Installed icon packs, package name -> label (sorted by label). */
    static Map<String, String> installed(Context context) {
        PackageManager pm = context.getPackageManager();
        Map<String, String> found = new HashMap<>();
        for (String action : PACK_ACTIONS) {
            for (ResolveInfo ri : pm.queryIntentActivities(new Intent(action), 0)) {
                found.put(ri.activityInfo.packageName, String.valueOf(ri.loadLabel(pm)));
            }
        }
        Intent apex = new Intent(Intent.ACTION_MAIN).addCategory("com.anddoes.launcher.THEME");
        for (ResolveInfo ri : pm.queryIntentActivities(apex, 0)) {
            found.put(ri.activityInfo.packageName, String.valueOf(ri.loadLabel(pm)));
        }
        List<Map.Entry<String, String>> list = new ArrayList<>(found.entrySet());
        Collator c = Collator.getInstance(Locale.KOREAN);
        list.sort((a, b) -> c.compare(a.getValue(), b.getValue()));
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : list) out.put(e.getKey(), e.getValue());
        return out;
    }

    /** Loads a pack, or returns null if it isn't installed or can't be read. */
    static IconPack load(Context context, String packageName) {
        if (packageName == null || packageName.isEmpty()) return null;
        try {
            return new IconPack(context, packageName);
        } catch (Exception e) {
            return null;
        }
    }

    private IconPack(Context context, String packageName) throws Exception {
        this.packageName = packageName;
        res = context.getPackageManager().getResourcesForApplication(packageName);
        XmlPullParser parser;
        InputStream asset = null;
        int xmlId = res.getIdentifier("appfilter", "xml", packageName);
        if (xmlId != 0) {
            parser = res.getXml(xmlId);
        } else {
            asset = res.getAssets().open("appfilter.xml");
            parser = XmlPullParserFactory.newInstance().newPullParser();
            parser.setInput(asset, "UTF-8");
        }
        try {
            for (int ev = parser.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = parser.next()) {
                if (ev != XmlPullParser.START_TAG) continue;
                switch (parser.getName()) {
                    case "item": {
                        String component = parser.getAttributeValue(null, "component");
                        String drawable = parser.getAttributeValue(null, "drawable");
                        if (component != null && drawable != null && component.startsWith("ComponentInfo{")) {
                            map.put(component.substring(14, component.length() - 1), drawable);
                        }
                        break;
                    }
                    case "iconback":
                        for (int i = 0; i < parser.getAttributeCount(); i++) backs.add(parser.getAttributeValue(i));
                        break;
                    case "iconmask":
                        mask = parser.getAttributeValue(null, "img1");
                        break;
                    case "iconupon":
                        front = parser.getAttributeValue(null, "img1");
                        break;
                    case "scale":
                        String f = parser.getAttributeValue(null, "factor");
                        if (f != null) scale = Float.parseFloat(f);
                        break;
                    default:
                        break;
                }
            }
        } finally {
            if (asset != null) asset.close();
        }
    }

    /** One drawable of a pack by name (for an icon chosen by hand), or null. */
    static Drawable single(Context context, String packageName, String name) {
        try {
            Resources r = context.getPackageManager().getResourcesForApplication(packageName);
            int id = r.getIdentifier(name, "drawable", packageName);
            return id == 0 ? null : r.getDrawable(id, null);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Every icon a pack offers, by drawable name: from its {@code drawable.xml} (the usual list for
     * icon pickers), else the drawables named in {@code appfilter.xml}.
     */
    List<String> allIcons(Context context) {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
        try {
            int xmlId = res.getIdentifier("drawable", "xml", packageName);
            if (xmlId != 0) {
                XmlPullParser parser = res.getXml(xmlId);
                for (int ev = parser.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = parser.next()) {
                    if (ev == XmlPullParser.START_TAG && "item".equals(parser.getName())) {
                        String d = parser.getAttributeValue(null, "drawable");
                        if (d != null && res.getIdentifier(d, "drawable", packageName) != 0) out.add(d);
                    }
                }
            }
        } catch (Exception ignored) {
            // fall back to the appfilter names
        }
        if (out.isEmpty()) {
            for (String d : map.values()) if (res.getIdentifier(d, "drawable", packageName) != 0) out.add(d);
        }
        return new ArrayList<>(out);
    }

    Drawable byName(String name) {
        return drawable(name);
    }

    private Drawable drawable(String name) {
        if (name == null) return null;
        int id = res.getIdentifier(name, "drawable", packageName);
        if (id == 0) return null;
        try {
            return res.getDrawable(id, null);
        } catch (Resources.NotFoundException e) {
            return null;
        }
    }

    /** The pack's icon for an activity; for unknown apps the original drawn on the pack's back layer (or null). */
    Drawable icon(ComponentName component, Drawable original, int sizePx) {
        String key = component.flattenToString();
        if (cache.containsKey(key)) return cache.get(key);
        Drawable result = drawable(map.get(component.getPackageName() + "/" + component.getClassName()));
        if (result == null && !backs.isEmpty() && original != null) {
            result = compose(original, sizePx, Math.abs(key.hashCode()) % backs.size());
        }
        cache.put(key, result);
        return result;
    }

    private Drawable compose(Drawable original, int size, int backIndex) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Drawable back = drawable(backs.get(backIndex));
        if (back != null) {
            back.setBounds(0, 0, size, size);
            back.draw(c);
        }
        int inset = Math.round(size * (1f - scale) / 2f);
        original.setBounds(inset, inset, size - inset, size - inset);
        original.draw(c);
        Drawable m = drawable(mask);
        if (m != null) {
            Bitmap maskBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            m.setBounds(0, 0, size, size);
            m.draw(new Canvas(maskBmp));
            Paint p = new Paint();
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            c.drawBitmap(maskBmp, 0, 0, p);
        }
        Drawable up = drawable(front);
        if (up != null) {
            up.setBounds(0, 0, size, size);
            up.draw(c);
        }
        return new BitmapDrawable(res, out);
    }
}
