package com.myapp.autoreply;

import android.graphics.drawable.Icon;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** The ON / OFF switch in the quick settings panel (pull down from the top of the screen). */
public class RupsyTile extends TileService {
    @Override public void onStartListening() { paint(); }

    @Override public void onClick() {
        Store.setEnabled(this, !Store.enabled(this));
        paint();
    }

    private void paint() {
        Tile t = getQsTile();
        if (t == null) return;
        boolean on = Store.enabled(this);
        t.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.setLabel("Rupsy");
        if (android.os.Build.VERSION.SDK_INT >= 29) t.setSubtitle(on ? "On" : "Off");
        t.setIcon(Icon.createWithResource(this, R.drawable.ic_tile));
        t.updateTile();
    }
}
