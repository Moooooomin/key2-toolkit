package io.github.moooooomin.key2toolkit.touchpad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Walks the HID report descriptors the way the kernel does (short items, global report size and
 * count) and checks that collections close and that the input reports have the size the service
 * writes. A wrong byte here makes the kernel reject the device, which can't be seen on a PC.
 */
public class HidDescriptorsTest {

    /** Input report bits (all reports together) and whether collections balance. */
    private static int[] walk(byte[] d) {
        int i = 0, depth = 0, size = 0, count = 0, bits = 0, reportIds = 0;
        while (i < d.length) {
            int prefix = d[i] & 0xFF;
            int len = prefix & 0x03;
            if (len == 3) len = 4;
            int type = (prefix >> 2) & 0x03, tag = prefix >> 4;
            assertTrue("item runs past the end at " + i, i + len < d.length + 1);
            int value = 0;
            for (int k = 0; k < len; k++) value |= (d[i + 1 + k] & 0xFF) << (8 * k);
            if (type == 0) {   // main
                if (tag == 0x8) bits += size * count;    // Input
                if (tag == 0xA) depth++;                 // Collection
                if (tag == 0xC) depth--;                 // End Collection
                assertTrue("end collection without collection", depth >= 0);
            } else if (type == 1) {   // global
                if (tag == 0x7) size = value;            // Report Size
                if (tag == 0x9) count = value;           // Report Count
                if (tag == 0x8) reportIds++;             // Report ID
            }
            i += 1 + len;
        }
        return new int[] {bits, depth, reportIds};
    }

    @Test
    public void mouseReportIsSevenBytes() {
        int[] r = walk(HidDescriptors.MOUSE);
        assertEquals("collections balanced", 0, r[1]);
        assertEquals("no report id", 0, r[2]);
        assertEquals(HidDescriptors.MOUSE_REPORT * 8, r[0]);
    }

    @Test
    public void touchReportIsEightBytesWithId() {
        int[] r = walk(HidDescriptors.TOUCH);
        assertEquals("collections balanced", 0, r[1]);
        assertEquals("one report id", 1, r[2]);
        assertEquals((HidDescriptors.TOUCH_REPORT - 1) * 8, r[0]);
    }
}
