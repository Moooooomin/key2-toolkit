package io.github.moooooomin.key2launcher;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateCheckerTest {
    @Test
    public void comparesVersionsByNumber() {
        assertTrue(UpdateChecker.newer("0.7.10", "0.7.9"));
        assertTrue(UpdateChecker.newer("0.7.0", "0.6.7"));
        assertTrue(UpdateChecker.newer("1.0", "0.9.9"));
        assertFalse(UpdateChecker.newer("0.6.7", "0.6.7"));
        assertFalse(UpdateChecker.newer("0.6.6", "0.6.7"));
        assertFalse(UpdateChecker.newer("0.7.0", null));          // not installed: nothing to update
        assertFalse(UpdateChecker.newer("0.6.7", "0.6.7-debug"));  // build suffix ignored
    }
}
