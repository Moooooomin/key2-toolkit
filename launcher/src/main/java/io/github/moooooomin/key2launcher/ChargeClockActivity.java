package io.github.moooooomin.key2launcher;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.WindowInsets;

import androidx.appcompat.app.AppCompatActivity;

/** A look at the charging clock from the settings, without waiting for the screen saver. */
public class ChargeClockActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        ChargeClockView clock = new ChargeClockView(this);
        clock.setOnClickListener(v -> finish());
        setContentView(clock);
        if (getWindow().getInsetsController() != null) getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) return super.onKeyDown(keyCode, event);
        finish();
        return true;
    }
}
