package io.github.moooooomin.key2toolkit.macro;

import android.os.Handler;

import java.util.ArrayList;
import java.util.List;

/** Does a macro's steps one after another, with a moment for the app between them. Main thread. */
public final class MacroRunner {

    /** What the key service does for a macro; false: it couldn't, and the macro stops there. */
    public interface Host {
        boolean type(String text);

        boolean chord(int metaState, int keyCode);

        boolean open(String pkg);

        boolean perform(String action);
    }

    private static final int MAX_WAIT_MS = 10_000;

    private final Handler handler;
    private final Host host;
    private final Runnable stopped;
    private List<String> steps;
    private int next;
    private final Runnable step = this::step;

    /** {@code stopped} runs when a step couldn't be done. */
    public MacroRunner(Handler handler, Host host, Runnable stopped) {
        this.handler = handler;
        this.host = host;
        this.stopped = stopped;
    }

    public void run(List<String> steps) {
        cancel();
        this.steps = new ArrayList<>(steps);
        next = 0;
        step();
    }

    public boolean running() {
        return steps != null;
    }

    public void cancel() {
        handler.removeCallbacks(step);
        steps = null;
    }

    private void step() {
        if (steps == null) return;
        if (next >= steps.size()) {
            steps = null;
            return;
        }
        String s = steps.get(next++);
        boolean done = true;
        if (s.startsWith(MacroStore.TEXT)) done = host.type(s.substring(MacroStore.TEXT.length()));
        else if (s.startsWith(MacroStore.APP)) done = host.open(s.substring(MacroStore.APP.length()));
        else if (s.startsWith(MacroStore.CHORD)) done = host.chord(MacroStore.chord(s)[0], MacroStore.chord(s)[1]);
        else if (!s.startsWith(MacroStore.WAIT) && MacroStore.nameOf(s) == null) done = host.perform(s);   // (a macro never starts another)
        if (steps == null) return;   // stopped by what it did
        if (!done) {
            steps = null;
            stopped.run();
            return;
        }
        handler.postDelayed(step, pause(s));
    }

    /** How long the app needs after a step. */
    static long pause(String step) {
        if (step.startsWith(MacroStore.WAIT)) return Math.max(0, Math.min(MAX_WAIT_MS, MacroStore.number(step)));
        if (step.startsWith(MacroStore.APP)) return 1000;
        if (step.startsWith(MacroStore.TEXT)) return 200;
        return step.startsWith(MacroStore.CHORD) || step.startsWith("key:") ? 120 : 500;
    }
}
