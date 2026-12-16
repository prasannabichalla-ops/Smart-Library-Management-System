package com.smartlibrary.util;

/** Helpers for building safe SQL "LIKE" search text. */
public final class SqlText {
    private SqlText() { }

    /** Turns user text into a %text% pattern; % and _ typed by the user are treated as normal letters. */
    public static String contains(String text) {
        String t = text == null ? "" : text.trim();
        t = t.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + t + "%";
    }
}
