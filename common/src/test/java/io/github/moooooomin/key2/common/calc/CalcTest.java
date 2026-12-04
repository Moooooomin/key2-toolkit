package io.github.moooooomin.key2.common.calc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CalcTest {

    @Test
    public void precedenceParenthesesAndPower() {
        assertEquals(14.0, Calc.evaluate("2+3*4"), 1e-9);
        assertEquals(20.0, Calc.evaluate("(2+3)*4"), 1e-9);
        assertEquals(512.0, Calc.evaluate("2^3^2"), 1e-9);
        assertEquals(-6.0, Calc.evaluate("-2*3"), 1e-9);
        assertEquals(2.5, Calc.evaluate("10÷4"), 1e-9);
        assertEquals(12.0, Calc.evaluate("3×4"), 1e-9);
    }

    @Test
    public void incompleteOrNotMath() {
        assertNull(Calc.evaluate("2+"));
        assertNull(Calc.evaluate("(1+2"));
        assertNull(Calc.evaluate("1/0"));
        assertTrue(Calc.looksLikeMath("12*3"));
        assertFalse(Calc.looksLikeMath("1234"));
        assertFalse(Calc.looksLikeMath("카카오"));
    }

    @Test
    public void formatting() {
        assertEquals("1,234", Calc.format(1234));
        assertEquals("0.5", Calc.format(0.5));
    }
}
