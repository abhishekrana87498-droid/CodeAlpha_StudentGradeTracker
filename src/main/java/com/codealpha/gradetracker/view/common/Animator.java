package com.codealpha.gradetracker.view.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import javax.swing.JLabel;
import javax.swing.Timer;

/** ONE shared 60 fps timer drives every animation (ease-out cubic). Honours the reduce-motion setting. */
public final class Animator {
    private record Anim(long start, int ms, DoubleConsumer step, Runnable done) { }

    private static final List<Anim> ACTIVE = new ArrayList<>();
    private static final Timer TIMER = new Timer(16, e -> tick());

    private Animator() { }

    /** step receives eased progress 0..1 on the EDT; done may be null. */
    public static void run(int ms, DoubleConsumer step, Runnable done) {
        if (Theme.reduceMotion() || ms <= 0) {
            step.accept(1);
            if (done != null) done.run();
            return;
        }
        ACTIVE.add(new Anim(System.nanoTime(), ms, step, done));
        TIMER.start();
    }

    public static void countUp(JLabel label, double target, int decimals, String suffix, int delayMs) {
        String format = "%." + decimals + "f%s";
        Runnable go = () -> run(600, p -> label.setText(String.format(Locale.ROOT, format, target * p, suffix)), null);
        if (delayMs <= 0) { go.run(); return; }
        Timer t = new Timer(delayMs, e -> go.run());
        t.setRepeats(false);
        t.start();
    }

    private static void tick() {
        long now = System.nanoTime();
        for (Anim a : new ArrayList<>(ACTIVE)) {
            double t = Math.min(1, (now - a.start()) / (a.ms() * 1_000_000.0));
            a.step().accept(1 - Math.pow(1 - t, 3));
            if (t >= 1) {
                ACTIVE.remove(a);
                if (a.done() != null) a.done().run();
            }
        }
        if (ACTIVE.isEmpty()) TIMER.stop();
    }
}
