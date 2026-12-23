package io.github.luneto10.machiavillager.domain.informant;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** What the informant has overheard on one visit, bounded like the report that carries it. Pure Java. */
public final class HeardLines {
    /** The same limits as the informant_report schema. */
    public static final int MAX_LINES = 8;
    public static final int MAX_LENGTH = 256;

    private final Deque<String> lines = new ArrayDeque<>();

    /** Keeps the line, dropping the oldest past the limit. A blank line says nothing and is ignored. */
    public void add(String line) {
        if (line.isBlank()) {
            return;
        }
        if (lines.size() == MAX_LINES) {
            lines.removeFirst();
        }
        lines.addLast(line.length() > MAX_LENGTH ? line.substring(0, MAX_LENGTH) : line);
    }

    /** Forgets everything: he was caught. */
    public void clear() {
        lines.clear();
    }

    /** The lines, oldest first. */
    public List<String> lines() {
        return List.copyOf(lines);
    }
}
