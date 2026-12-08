package io.github.moooooomin.key2toolkit.shade;

import android.content.ComponentName;
import android.content.Context;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick settings tile: privacy shade on / off. */
public class ShadeTile extends TileService {

    private static Context app;

    @Override
    public void onStartListening() {
        app = getApplicationContext();
        update();
    }

    @Override
    public void onClick() {
        PrivacyShade.toggle(this);
        update();
    }

    private void update() {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setState(PrivacyShade.shown() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    static void requestUpdate() {
        if (app != null) {
            TileService.requestListeningState(app, new ComponentName(app, ShadeTile.class));
        }
    }
}
