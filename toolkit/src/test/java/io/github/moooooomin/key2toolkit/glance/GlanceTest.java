package io.github.moooooomin.key2toolkit.glance;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Notification;

import org.junit.Test;

public class GlanceTest {

    @Test
    public void onlyWhatWouldMakeASound() {
        assertTrue(Glance.worth(true, 0, true));
        assertTrue(Glance.worth(true, Notification.FLAG_AUTO_CANCEL, true));
        assertFalse("silent, or held back by Do Not Disturb", Glance.worth(true, 0, false));
        assertFalse("can't be cleared", Glance.worth(false, 0, true));
        assertFalse(Glance.worth(true, Notification.FLAG_GROUP_SUMMARY, true));
        assertFalse(Glance.worth(true, Notification.FLAG_ONGOING_EVENT, true));
        assertFalse(Glance.worth(true, Notification.FLAG_FOREGROUND_SERVICE, true));
    }

    @Test
    public void nightIsElevenToSeven() {
        assertTrue(Glance.night(23));
        assertTrue(Glance.night(0));
        assertTrue(Glance.night(6));
        assertFalse(Glance.night(7));
        assertFalse(Glance.night(22));
    }
}
