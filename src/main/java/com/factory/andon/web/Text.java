package com.factory.andon.web;

import java.util.List;
import java.util.Locale;

final class Text {
    static final int MAX_BULK = 1000;

    private Text() {}

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    static String keyword(String q) {
        String s = blankToNull(q);
        return s == null ? null : s.toLowerCase(Locale.ROOT);
    }

    static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    static String truncate(String s, int max) {
        return s != null && s.length() > max ? s.substring(0, max) : s;
    }

    static List<String> rows(String text) {
        if (text == null) return List.of();
        return text.lines().limit(MAX_BULK).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
