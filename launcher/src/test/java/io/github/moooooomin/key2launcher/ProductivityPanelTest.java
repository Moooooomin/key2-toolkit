package io.github.moooooomin.key2launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** To-dos are typed one after another: Enter must not take the cursor out of the field. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class ProductivityPanelTest {

    private static EditText field(View v) {
        if (v instanceof EditText) return (EditText) v;
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                EditText found = field(((ViewGroup) v).getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    public void enterKeepsTheCursorInTheField() throws Exception {
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        activity.getSharedPreferences("productivity", Context.MODE_PRIVATE).edit().putInt("tab", ProductivityPanel.TAB_TODO).commit();
        ProductivityPanel panel = new ProductivityPanel(activity, 0, 0, new ProductivityPanel.Host() {
            @Override public void requestPermission(String permission, Runnable granted) { }
            @Override public void onPanelClosed() { }
        });
        activity.setContentView(panel);
        EditText field = field(panel);
        assertNotNull(field);
        assertTrue(field.requestFocus());
        for (String text : new String[] {"milk", "book"}) {
            field.setText(text);
            field.onEditorAction(EditorInfo.IME_ACTION_DONE);
            assertSame(field, field(panel));
            assertTrue("still typing", field.isFocused());
            assertEquals("", field.getText().toString());
        }
        JSONArray saved = new JSONArray(activity.getSharedPreferences("productivity", Context.MODE_PRIVATE).getString("todos", "[]"));
        assertEquals(2, saved.length());
        assertEquals("book", saved.getJSONObject(1).getString("t"));
    }
}
