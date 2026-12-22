package com.helpdesk.repositories;

import java.util.Locale;

/** Construit des motifs LIKE insensibles à la casse en échappant les jokers saisis par l'utilisateur. */
public final class SearchPatterns {

    public static final char ESCAPE = '\\';

    private SearchPatterns() {
    }

    public static String contains(String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
