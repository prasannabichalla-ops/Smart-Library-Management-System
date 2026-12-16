package com.smartlibrary.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Turns the date text stored by SQLite ("2026-03-05 14:30:12") into friendly text
 * ("5 Mar 2026"). SQLite's CURRENT_TIMESTAMP is in UTC, so times are UTC too.
 */
public final class DateText {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private DateText() { }

    public static String date(String sqlite) {
        if (sqlite == null || sqlite.isBlank()) return "";
        try {
            return LocalDate.parse(sqlite.trim().substring(0, 10)).format(DATE);
        } catch (RuntimeException e) {
            return sqlite;
        }
    }

    public static String dateTime(String sqlite) {
        if (sqlite == null || sqlite.isBlank()) return "";
        try {
            return LocalDateTime.parse(sqlite.trim().replace(' ', 'T')).format(DATE_TIME);
        } catch (RuntimeException e) {
            return date(sqlite);
        }
    }
}
