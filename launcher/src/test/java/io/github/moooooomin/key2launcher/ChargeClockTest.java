package io.github.moooooomin.key2launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.os.BatteryManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The charging clock's battery line and night hours. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ChargeClockTest {

    private static final int CHARGING = BatteryManager.BATTERY_STATUS_CHARGING;

    @Test
    public void batteryLine() {
        long now = new java.util.GregorianCalendar(2026, 11, 23, 1, 10).getTimeInMillis();
        assertEquals("86%", ChargeClockView.batteryText(86, BatteryManager.BATTERY_STATUS_DISCHARGING, -1, now, true));
        assertTrue(ChargeClockView.batteryText(86, CHARGING, 2 * 3600_000L, now, true).contains("03:10"));
        String unknown = ChargeClockView.batteryText(86, CHARGING, -1, now, true);
        assertEquals(2, unknown.split(" · ").length);
        String full = ChargeClockView.batteryText(100, CHARGING, -1, now, true);
        assertEquals(full, ChargeClockView.batteryText(100, BatteryManager.BATTERY_STATUS_FULL, 0, now, true));
        assertFalse(full.equals(ChargeClockView.batteryText(99, CHARGING, -1, now, true)));
    }

    @Test
    public void night() {
        assertTrue(ChargeClockView.nightHour(22));
        assertTrue(ChargeClockView.nightHour(6));
        assertFalse(ChargeClockView.nightHour(7));
        assertFalse(ChargeClockView.nightHour(21));
    }
}
