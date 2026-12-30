package com.codealpha.gradetracker.service;

import java.util.*;

/** In-memory undo/redo (Command pattern), last 20 actions. UI-free; controllers call it from the EDT. */
public final class UndoManager {
    public interface Command { String label(); void undo(); void redo(); }

    private static final int LIMIT = 20;
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    /** Call after the action has been executed. */
    public synchronized void record(Command c) {
        undoStack.push(c);
        redoStack.clear();
        while (undoStack.size() > LIMIT) undoStack.removeLast();
    }

    /** Returns the label of what was undone, or empty when there is nothing to undo. */
    public synchronized Optional<String> undo() {
        Command c = undoStack.poll();
        if (c == null) return Optional.empty();
        c.undo();
        redoStack.push(c);
        return Optional.of(c.label());
    }

    public synchronized Optional<String> redo() {
        Command c = redoStack.poll();
        if (c == null) return Optional.empty();
        c.redo();
        undoStack.push(c);
        return Optional.of(c.label());
    }
}
