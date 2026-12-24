package com.factory.andon.web;

import java.util.List;
import java.util.Objects;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component("faults")
public class FaultCatalog {
    public record Item(String code, String vi, String en, String zh, Integer causeId, boolean active) {}

    private final JdbcTemplate db;
    private volatile List<Item> cache;

    public FaultCatalog(JdbcTemplate db) { this.db = db; }

    private List<Item> all() {
        List<Item> c = cache;
        if (c == null) {
            c = db.query("SELECT code, name_vi, name_en, name_zh, cause_id, active FROM fault_type ORDER BY sort_order, code",
                (r, i) -> new Item(r.getString(1), r.getString(2), r.getString(3), r.getString(4),
                    r.getObject(5, Integer.class), r.getBoolean(6)));
            cache = c;
        }
        return c;
    }

    private void write(String sql, Object... args) {
        db.update(sql, args);
        cache = null;
    }

    private Item find(String code) {
        return all().stream().filter(f -> f.code().equals(code)).findFirst().orElse(null);
    }

    public List<Item> active() { return all().stream().filter(Item::active).toList(); }

    public List<String> activeCodes() { return active().stream().map(Item::code).toList(); }

    public List<String> allCodes() { return all().stream().map(Item::code).toList(); }

    public List<String> codesFor(Integer causeId) {
        return active().stream().filter(f -> f.causeId() == null || f.causeId().equals(causeId)).map(Item::code).toList();
    }

    public Integer causeOf(String code) {
        Item f = find(code);
        return f == null ? null : f.causeId();
    }

    public String name(String code) {
        if (code == null) return null;
        Item f = find(code);
        if (f == null) return code;
        String lang = LocaleContextHolder.getLocale().getLanguage();
        String n = "en".equals(lang) ? f.en() : "zh".equals(lang) ? f.zh() : f.vi();
        return n == null || n.isEmpty() ? f.vi() : n;
    }

    public boolean add(String vi, String en, String zh, Integer causeId) {
        if (vi.isEmpty() || vi.length() > 50 || en.length() > 50 || zh.length() > 50) return false;
        boolean sameName = false;
        for (Item f : all()) {
            if (!f.vi().equalsIgnoreCase(vi) || !Objects.equals(f.causeId(), causeId)) continue;
            if (f.active()) return false;
            write("UPDATE fault_type SET active = 1 WHERE code = ?", f.code());
            sameName = true;
            break;
        }
        if (!sameName) {
            write("INSERT INTO fault_type (code, name_vi, name_en, name_zh, sort_order, active, cause_id) VALUES (?,?,?,?,100,1,?)",
                "F" + Long.toString(System.currentTimeMillis(), 36).toUpperCase(), vi, en, zh, causeId);
        }
        return true;
    }

    public boolean remove(String code) {
        long shared = active().stream().filter(f -> f.causeId() == null).count();
        Item f = find(code);
        if (f == null || (f.causeId() == null && shared <= 1)) return false;
        write("UPDATE fault_type SET active = 0 WHERE code = ?", code);
        return true;
    }
}
