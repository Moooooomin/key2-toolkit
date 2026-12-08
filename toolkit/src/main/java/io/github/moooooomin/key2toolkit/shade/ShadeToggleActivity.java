package io.github.moooooomin.key2toolkit.shade;

import android.app.Activity;
import android.os.Bundle;

/** No screen: toggles the privacy shade (app shortcut "프라이버시 셰이드", or a launcher letter shortcut). */
public class ShadeToggleActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PrivacyShade.toggle(this);
        finish();
    }
}
