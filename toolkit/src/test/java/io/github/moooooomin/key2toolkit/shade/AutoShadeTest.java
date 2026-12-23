package io.github.moooooomin.key2toolkit.shade;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Collections;
import java.util.Set;

/** When the shade comes up and goes away by itself. */
public class AutoShadeTest {

    private final Set<String> bank = Collections.singleton("bank");
    private final AutoShade auto = new AutoShade();

    @Test
    public void upInTheAppAndAwayOutside() {
        assertEquals(AutoShade.NOTHING, auto.next("home", bank, false));
        assertEquals(AutoShade.SHOW, auto.next("bank", bank, false));
        assertEquals(AutoShade.NOTHING, auto.next("bank", bank, true));
        assertEquals(AutoShade.NOTHING, auto.next(null, bank, true));
        assertEquals(AutoShade.NOTHING, auto.next("com.android.systemui", bank, true));
        assertEquals(AutoShade.HIDE, auto.next("home", bank, true));
        assertEquals(AutoShade.SHOW, auto.next("bank", bank, false));
    }

    @Test
    public void closedByHandStaysClosedUntilTheAppIsOpenedAgain() {
        auto.next("bank", bank, false);
        assertEquals(AutoShade.NOTHING, auto.next("bank", bank, false));
        assertEquals(AutoShade.NOTHING, auto.next("com.android.systemui", bank, false));
        assertEquals(AutoShade.NOTHING, auto.next("bank", bank, false));
        assertEquals(AutoShade.NOTHING, auto.next("home", bank, false));
        assertEquals(AutoShade.SHOW, auto.next("bank", bank, false));
    }

    @Test
    public void aShadePutUpByHandStays() {
        assertEquals(AutoShade.NOTHING, auto.next("home", bank, true));
        assertEquals(AutoShade.NOTHING, auto.next("bank", bank, true));
        assertEquals(AutoShade.NOTHING, auto.next("home", bank, true));
    }
}
