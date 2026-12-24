package com.factory.andon.web;

import jakarta.servlet.http.HttpServletRequest;
import com.factory.andon.model.AndonAsset;
import com.factory.andon.model.AndonDevice;
import com.factory.andon.repo.AssetRepository;
import com.factory.andon.repo.DeviceRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/devices")
public class DeviceController {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_-]{1,50}$");
    private static final Pattern ASSET = Pattern.compile("^[A-Za-z0-9._-]{1,50}$");
    private static final int MAX_NOTE = 200;
    private final DeviceRepository devices;
    private final AssetRepository assets;
    private final Flash flash;
    @Value("${app.base-url}") private String baseUrl;

    public DeviceController(DeviceRepository devices, AssetRepository assets, Flash flash) {
        this.devices = devices;
        this.assets = assets;
        this.flash = flash;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, HttpServletRequest req,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       Model model) {
        List<AndonDevice> all = devices.findAllByOrderByQrNameAsc();
        Map<String, List<AndonAsset>> byQr = byDevice(assets.findAllWithDevice());
        List<AndonDevice> shown = select(all, byQr, q, status);
        Map<String, Integer> assetCount = byQr.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().size()));
        var pg = Paging.of(shown, page, req);
        model.addAttribute("pg", pg);
        model.addAttribute("devices", pg.items());
        model.addAttribute("assetCount", assetCount);
        model.addAttribute("total", all.size());
        model.addAttribute("q", Text.blankToNull(q));
        model.addAttribute("status", status);
        model.addAttribute("baseUrl", baseUrl);
        return "devices";
    }

    static Map<String, List<AndonAsset>> byDevice(List<AndonAsset> list) {
        return list.stream().collect(Collectors.groupingBy(a -> a.getDevice().getQrName()));
    }

    static List<AndonDevice> select(List<AndonDevice> all, Map<String, List<AndonAsset>> byQr, String q, String status) {
        String kw = Text.keyword(q);
        return all.stream()
            .filter(d -> kw == null || Text.contains(d.getQrName(), kw) || Text.contains(d.getNote(), kw)
                || byQr.getOrDefault(d.getQrName(), List.of()).stream()
                       .anyMatch(a -> Text.contains(a.getAssetCode(), kw)))
            .filter(d -> matchesStatus(d.isActive(), status))
            .toList();
    }

    private static boolean matchesStatus(boolean active, String status) {
        if ("active".equals(status)) return active;
        if ("inactive".equals(status)) return !active;
        return true;
    }

    @PostMapping
    public String add(@RequestParam(required = false) String qrName, @RequestParam(required = false) String note,
                      RedirectAttributes ra, Locale locale) {
        if (qrName == null || !NAME.matcher(qrName).matches()) {
            flash.error(ra, locale, "dev.err.name");
        } else if (devices.existsById(qrName)) {
            flash.error(ra, locale, "dev.err.exists");
        } else {
            AndonDevice d = new AndonDevice();
            d.setQrName(qrName);
            d.setNote(Text.truncate(note, MAX_NOTE));
            devices.save(d);
            flash.ok(ra, locale, "dev.added");
        }
        return "redirect:/admin/devices";
    }

    @PostMapping("/{qr}/toggle")
    public String toggle(@PathVariable String qr, RedirectAttributes ra, Locale locale) {
        devices.findById(qr).ifPresent(d -> { d.setActive(!d.isActive()); devices.save(d); });
        flash.ok(ra, locale, "dev.updated");
        return "redirect:/admin/devices";
    }

    @PostMapping("/{qr}/delete")
    public String delete(@PathVariable String qr, RedirectAttributes ra, Locale locale) {
        try {
            devices.deleteById(qr);
            flash.ok(ra, locale, "dev.deleted");
        } catch (DataIntegrityViolationException ex) {
            flash.error(ra, locale, "dev.err.inuse");
        }
        return "redirect:/admin/devices";
    }

    @GetMapping("/{qr}")
    public String detail(@PathVariable String qr,
                         @RequestParam(defaultValue = "0") int page, HttpServletRequest req,
                         @RequestParam(required = false) String q,
                         @RequestParam(required = false) String status,
                         Model model, RedirectAttributes ra, Locale locale) {
        AndonDevice dev = devices.findById(qr).orElse(null);
        if (dev == null) {
            flash.error(ra, locale, "dev.err.notfound");
            return "redirect:/admin/devices";
        }
        String kw = Text.keyword(q);
        List<AndonAsset> all = assets.findByDeviceQrNameOrderByAssetCodeAsc(qr);
        List<AndonAsset> shown = all.stream()
            .filter(a -> kw == null || Text.contains(a.getAssetCode(), kw) || Text.contains(a.getNote(), kw))
            .filter(a -> matchesStatus(a.isActive(), status))
            .toList();
        model.addAttribute("device", dev);
        var pg = Paging.of(shown, page, req);
        model.addAttribute("pg", pg);
        model.addAttribute("assets", pg.items());
        model.addAttribute("total", all.size());
        model.addAttribute("activeCount", all.stream().filter(AndonAsset::isActive).count());
        model.addAttribute("q", Text.blankToNull(q));
        model.addAttribute("status", status);
        model.addAttribute("baseUrl", baseUrl);
        return "device-detail";
    }

    
    @PostMapping("/{qr}/assets")
    public String addAssets(@PathVariable String qr, @RequestParam(required = false) String codes,
                            RedirectAttributes ra, Locale locale) {
        AndonDevice dev = devices.findById(qr).orElse(null);
        if (dev == null) {
            flash.error(ra, locale, "dev.err.notfound");
            return "redirect:/admin/devices";
        }
        int added = 0;
        List<String> skipped = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String line : Text.rows(codes)) {
            String[] parts = line.split("[,;\\t]", 2);
            String code = parts[0].trim();
            String note = parts.length > 1 ? Text.truncate(parts[1].trim(), MAX_NOTE) : "";
            if (!ASSET.matcher(code).matches() || !seen.add(code.toLowerCase(Locale.ROOT)) || assets.existsById(code)) {
                skipped.add(Text.truncate(code, 50));
                continue;
            }
            AndonAsset a = new AndonAsset();
            a.setAssetCode(code);
            a.setDevice(dev);
            a.setNote(note.isEmpty() ? null : note);
            assets.save(a);
            added++;
        }
        flash.bulk(ra, locale, "dev.assets", added, skipped);
        return "redirect:/admin/devices/" + qr;
    }

    @PostMapping("/{qr}/assets/{code}/toggle")
    public String toggleAsset(@PathVariable String qr, @PathVariable String code, RedirectAttributes ra, Locale locale) {
        assets.findById(code).filter(a -> a.getDevice().getQrName().equals(qr))
            .ifPresent(a -> { a.setActive(!a.isActive()); assets.save(a); });
        flash.ok(ra, locale, "dev.updated");
        return "redirect:/admin/devices/" + qr;
    }

    @PostMapping("/{qr}/assets/{code}/delete")
    public String deleteAsset(@PathVariable String qr, @PathVariable String code, RedirectAttributes ra, Locale locale) {
        AndonAsset a = assets.findById(code).filter(x -> x.getDevice().getQrName().equals(qr)).orElse(null);
        if (a != null) {
            try {
                assets.delete(a);
                flash.ok(ra, locale, "dev.deleted");
            } catch (DataIntegrityViolationException ex) {
                flash.error(ra, locale, "dev.assets.err.inuse");
            }
        }
        return "redirect:/admin/devices/" + qr;
    }
}
