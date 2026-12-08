package io.github.moooooomin.key2toolkit.touchpad;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/** Quick settings tile: tap to switch the touch pad between its default (scrolling) and the cursor; long-press opens its settings. */
public class TouchpadTile extends TileService {

    static void requestUpdate(Context context) {
        try {
            TileService.requestListeningState(context, new ComponentName(context, TouchpadTile.class));
        } catch (RuntimeException ignored) {
            // tile not added
        }
    }

    @Override
    public void onStartListening() {
        update();
    }

    @Override
    public void onClick() {
        if (TouchpadService.running() == null) {
            open();
            return;
        }
        TouchpadPrefs.setMode(this, TouchpadPrefs.mode(this) == TouchpadPrefs.MODE_CURSOR
                ? TouchpadPrefs.MODE_SYSTEM : TouchpadPrefs.MODE_CURSOR);
        update();
    }

    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")   // the Intent form only below Android 14
    private void open() {
        Intent intent = new Intent(this, TouchpadActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE));
        } else {
            startActivityAndCollapse(intent);
        }
    }

    private void update() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean on = TouchpadService.running() != null;
        int mode = TouchpadPrefs.mode(this);
        tile.setLabel(Tr.t("터치패드"));
        tile.setIcon(Icon.createWithResource(this, io.github.moooooomin.key2.common.R.drawable.ic_m3_touch));
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(on ? (mode == TouchpadPrefs.MODE_CURSOR ? Tr.t("커서") : Tr.t("스크롤")) : Tr.t("꺼짐"));
        }
        tile.setState(on && mode == TouchpadPrefs.MODE_CURSOR ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }
}
