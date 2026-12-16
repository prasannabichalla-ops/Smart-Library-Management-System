package com.smartlibrary.model;

/** Small helper that turns "Anil Kumar" into "AK". */
final class Initials {
    private Initials() { }

    static String of(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + second).toUpperCase();
    }
}
