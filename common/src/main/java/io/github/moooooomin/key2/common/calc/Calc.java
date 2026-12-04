package io.github.moooooomin.key2.common.calc;

/**
 * Small calculator for the command palette: + - * / % ^, parentheses, unary minus, × ÷.
 * Returns null when the text isn't a complete expression. Pure Java so it can be unit-tested.
 */
public final class Calc {

    private final String s;
    private int pos;

    private Calc(String s) {
        this.s = s;
    }

    /** True when the text looks like arithmetic (digits with at least one operator). */
    public static boolean looksLikeMath(String text) {
        if (text == null) return false;
        String t = text.replace(" ", "");
        return t.matches("[0-9.()+\\-*/%^×÷x]+") && t.matches(".*[0-9].*") && t.matches(".*[+\\-*/%^×÷x].*")
                && !t.matches("^-?[0-9.]+$");
    }

    public static Double evaluate(String text) {
        if (text == null) return null;
        String t = text.replace(" ", "").replace('×', '*').replace('÷', '/').replace('x', '*');
        if (t.isEmpty()) return null;
        try {
            Calc c = new Calc(t);
            double v = c.sum();
            if (c.pos != t.length() || Double.isNaN(v) || Double.isInfinite(v)) return null;
            return v;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** "1234.5" -> "1,234.5"; whole numbers without ".0". */
    public static String format(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e15) return String.format(java.util.Locale.ROOT, "%,d", (long) v);
        String out = String.format(java.util.Locale.ROOT, "%,.10f", v);
        return out.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private char peek() {
        return pos < s.length() ? s.charAt(pos) : '\0';
    }

    private double sum() {
        double v = product();
        while (peek() == '+' || peek() == '-') {
            char op = s.charAt(pos++);
            double r = product();
            v = op == '+' ? v + r : v - r;
        }
        return v;
    }

    private double product() {
        double v = power();
        while (peek() == '*' || peek() == '/' || peek() == '%') {
            char op = s.charAt(pos++);
            double r = power();
            v = op == '*' ? v * r : op == '/' ? v / r : v % r;
        }
        return v;
    }

    private double power() {
        double base = unary();
        if (peek() == '^') {
            pos++;
            return Math.pow(base, power());   // right associative
        }
        return base;
    }

    private double unary() {
        if (peek() == '-') {
            pos++;
            return -unary();
        }
        if (peek() == '+') {
            pos++;
            return unary();
        }
        return atom();
    }

    private double atom() {
        if (peek() == '(') {
            pos++;
            double v = sum();
            if (peek() != ')') throw new IllegalStateException("missing )");
            pos++;
            return v;
        }
        int start = pos;
        while (Character.isDigit(peek()) || peek() == '.') pos++;
        if (start == pos) throw new IllegalStateException("number expected");
        return Double.parseDouble(s.substring(start, pos));
    }
}
