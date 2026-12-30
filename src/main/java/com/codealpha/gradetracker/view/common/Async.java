package com.codealpha.gradetracker.view.common;

import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;

/** Runs work off the EDT; both callbacks run on the EDT. */
public final class Async {
    private Async() { }

    public static <T> void run(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() { return work.get(); }

            @Override protected void done() {
                try { onSuccess.accept(get()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                catch (ExecutionException e) { onError.accept(e.getCause()); }
            }
        }.execute();
    }
}
