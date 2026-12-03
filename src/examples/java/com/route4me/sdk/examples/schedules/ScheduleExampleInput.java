package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.examples.utils.ExampleInput;
import java.util.List;

/** Reads the explicit route and schedule targets of these examples. */
final class ScheduleExampleInput {

    private ScheduleExampleInput() {
    }

    /** Returns one nonempty path ID from the environment, or prints why it cannot be used. */
    static String requiredId(String name) {
        List<String> values = ExampleInput.toList(name, System.getenv(name));
        if (values == null) {
            return null;
        }
        if (values.size() != 1) {
            System.err.println("Set " + name + " to one ID from your test account.");
            return null;
        }
        String value = values.get(0);
        if (".".equals(value) || "..".equals(value) || value.contains("/")
                || value.contains("\\") || value.contains(";")) {
            System.err.println(name + " must be one ID without path separators or semicolons.");
            return null;
        }
        return value;
    }
}
