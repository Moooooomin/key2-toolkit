package io.github.moooooomin.key2launcher;

import android.service.dreams.DreamService;

/** The charging clock as Android's screen saver: it comes up by itself while charging, once chosen in the settings. */
public class ChargeClockService extends DreamService {

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);   // any touch or key ends it
        setFullscreen(true);
        setScreenBright(!ChargeClockView.dimNow(this));
        setContentView(new ChargeClockView(this));
    }
}
