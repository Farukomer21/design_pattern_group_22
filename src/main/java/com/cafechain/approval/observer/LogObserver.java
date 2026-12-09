package com.cafechain.approval.observer;

import com.cafechain.approval.domain.Person;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Concrete observer that writes an audit log line for every event, so anyone running the program
 * can follow what happens to each request. It also keeps the lines in memory (e.g. for a GUI).
 */
public final class LogObserver implements RequestObserver {

    private final Consumer<String> output;
    private final List<String> lines = new ArrayList<>();

    public LogObserver(Consumer<String> output) {
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void onEvent(RequestEvent e) {
        String head = "[" + e.date() + "] #" + e.request().id() + " " + e.request().type().label();
        String body = switch (e.type()) {
            case CREATED -> "created by " + name(e.actor()) + " | " + e.message();
            case STATUS_CHANGED -> e.from() + " -> " + e.to() + " | " + e.message() + by(e.actor());
            case LEVEL_RAISED -> "LEVEL " + e.message();
            case ASSIGNED -> "assigned to " + e.assignee() + " | " + e.message();
            case STEP_APPROVED -> e.message() + by(e.actor());
            case NOTE -> "note: " + e.message();
        };
        String line = "LOG     " + head + " | " + body;
        lines.add(line);
        output.accept(line);
    }

    public List<String> lines() {
        return Collections.unmodifiableList(lines);
    }

    private static String name(Person p) {
        return p == null ? "system" : p.name();
    }

    private static String by(Person p) {
        return p == null ? " (system)" : " (by " + p.name() + ")";
    }
}
