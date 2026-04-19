package edu.duke.ece651.factorysim.model;

import java.util.Locale;

/**
 * Request-selection policies for buildings.
 *
 * <p>This is a constant class instead of an enum because the Clover
 * instrumentation used by the project does not handle top-level enum files
 * reliably in this codebase.
 */
public final class RequestPolicy {
    public static final RequestPolicy FIFO = new RequestPolicy("fifo");
    public static final RequestPolicy READY = new RequestPolicy("ready");
    public static final RequestPolicy SJF = new RequestPolicy("sjf");

    private static final RequestPolicy[] VALUES = { FIFO, READY, SJF };

    private final String displayName;

    private RequestPolicy(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static RequestPolicy[] values() {
        return VALUES.clone();
    }

    public static RequestPolicy fromName(String rawName) {
        String normalized = rawName.toLowerCase(Locale.ROOT);
        for (RequestPolicy policy : VALUES) {
            if (policy.displayName.equals(normalized)) {
                return policy;
            }
        }
        throw new IllegalArgumentException("Unknown request policy: " + rawName);
    }
}
