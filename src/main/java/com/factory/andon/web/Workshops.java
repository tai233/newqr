package com.factory.andon.web;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Workshops {
    public record Place(String shop, String line) {}

    private static final Pattern CODE = Pattern.compile("^([A-Z])(\\d+).*");

    private Workshops() {}

    public static Place place(String code) {
        String c = code.trim().toUpperCase(Locale.ROOT);
        if (c.matches("CN\\d.*")) return new Place("Chuyền ngoài", null);
        if (c.matches("SF\\d.*")) return new Place("Đế nhỏ", null);
        var m = CODE.matcher(c);
        if (!m.matches()) return new Place("Khác", null);
        String shop = "Xưởng " + (m.group(1).charAt(0) - 'A' + 1);
        return new Place(shop, shop + " - Lean " + m.group(2));
    }
}
