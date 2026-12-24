package com.factory.andon.model;

import java.util.List;

public final class RepairOptions {
    public static final List<String> ACTIONS = List.of("ADJUST", "REPLACE", "REPAIR", "OTHER");
    public static final List<String> RESULTS = List.of("DONE", "TEMP", "WAIT_PART");
    private RepairOptions() {}
}
