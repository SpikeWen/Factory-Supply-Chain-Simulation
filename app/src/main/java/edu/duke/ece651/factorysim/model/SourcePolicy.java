package edu.duke.ece651.factorysim.model;

import java.util.Locale;

/**
 * Source-selection policies for ingredient suppliers.
 *
 * <p>This is a constant class instead of an enum because the Clover
 * instrumentation used by the project does not handle top-level enum files
 * reliably in this codebase.
 */
public final class SourcePolicy {
    public static final SourcePolicy QLEN = new SourcePolicy("qlen");
    public static final SourcePolicy SIMPLE_LAT = new SourcePolicy("simplelat");
    public static final SourcePolicy RECURSIVE_LAT = new SourcePolicy("recursivelat");

    private static final SourcePolicy[] VALUES = {
            QLEN, SIMPLE_LAT, RECURSIVE_LAT
    };

    private final String displayName;

    private SourcePolicy(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static SourcePolicy[] values() {
        return VALUES.clone();
    }

    public static SourcePolicy fromName(String rawName) {
        String normalized = rawName.toLowerCase(Locale.ROOT);
        for (SourcePolicy policy : VALUES) {
            if (policy.displayName.equals(normalized)) {
                return policy;
            }
        }
        throw new IllegalArgumentException("Unknown source policy: " + rawName);
    }
}
