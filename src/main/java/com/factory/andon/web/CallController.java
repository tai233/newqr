package com.factory.andon.web;

import com.factory.andon.model.AndonDevice;
import com.factory.andon.repo.DeviceRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CallController {
    public record Item(String code, String name, String shop, String line, String dept, String begin, String end,
                       double minutes) {}

    private final ZiitecCalls ziitec;
    private final DeviceRepository devices;

    public CallController(ZiitecCalls ziitec, DeviceRepository devices) {
        this.ziitec = ziitec;
        this.devices = devices;
    }

    @GetMapping("/admin/calls")
    public String list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(required = false) String code, @RequestParam(defaultValue = "0") int page,
                       HttpServletRequest req, Model model) {
        if (to == null) to = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        if (from == null) from = to.minusDays(6);
        List<Item> items = new ArrayList<>();
        // Chi hien cac Andon co trong trang Ma QR (dang dung), giong Dashboard
        Set<String> codes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        devices.findAllByOrderByQrNameAsc().stream().filter(AndonDevice::isActive)
            .forEach(d -> codes.add(d.getQrName()));
        try {
            for (ZiitecCalls.Call c : ziitec.between(from, to)) {
                if (c.content() == null || c.begin() == null) continue;
                String[] p = c.content().split(",");
                String andon = p[0].trim();
                if (!codes.contains(andon)) continue;
                if (code != null && !code.isBlank() && !andon.equalsIgnoreCase(code.trim())) continue;
                var place = Workshops.place(andon);
                var end = LocalDateTime.parse(c.begin().replace(' ', 'T')).plusNanos(c.ms() * 1_000_000);
                items.add(new Item(andon, p.length > 2 ? p[1] : "", place.shop(), place.line(), p[p.length - 1],
                    c.begin(), end.withNano(0).toString().replace('T', ' '), Math.round(c.ms() / 6000.0) / 10.0));
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(getClass()).error("Ziitec query failed", e);
            model.addAttribute("ziitecError", true);
        }
        items.sort(Collections.reverseOrder(java.util.Comparator.comparing(Item::begin)));
        var pg = Paging.of(items, page, req);
        model.addAttribute("pg", pg);
        model.addAttribute("items", pg.items());
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("code", code);
        return "calls";
    }
}
