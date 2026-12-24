package com.factory.andon.web;

import com.factory.andon.repo.CauseRepository;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/faults")
public class FaultAdminController {
    private final FaultCatalog faults;
    private final Flash flash;
    private final CauseRepository causes;

    public FaultAdminController(FaultCatalog faults, Flash flash, CauseRepository causes) {
        this.faults = faults;
        this.flash = flash;
        this.causes = causes;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, jakarta.servlet.http.HttpServletRequest req,
                       @RequestParam(required = false) String dept, @RequestParam(required = false) String q,
                       Model model) {
        String d = clean(dept), k = clean(q).toLowerCase(Locale.ROOT);
        var items = faults.active().stream()
            .filter(f -> d.isEmpty() || (f.causeId() == null ? d.equals("0") : d.equals(String.valueOf(f.causeId()))))
            .filter(f -> k.isEmpty() || java.util.stream.Stream.of(f.vi(), f.en(), f.zh())
                .anyMatch(n -> n != null && n.toLowerCase(Locale.ROOT).contains(k)))
            .toList();
        var pg = Paging.of(items, page, req);
        model.addAttribute("pg", pg);
        model.addAttribute("items", pg.items());
        model.addAttribute("dept", d);
        model.addAttribute("q", clean(q));
        model.addAttribute("causes", causes.findAll(org.springframework.data.domain.Sort.by("causeId")));
        return "faults";
    }

    @PostMapping
    public String add(@RequestParam(required = false) String vi, @RequestParam(required = false) String en,
                      @RequestParam(required = false) String zh, @RequestParam(required = false) Integer causeId,
                      RedirectAttributes ra, Locale locale) {
        if (!faults.add(clean(vi), clean(en), clean(zh), causeId)) {
            flash.error(ra, locale, "faults.invalid");
        }
        return "redirect:/admin/faults";
    }

    private static String clean(String s) { return s == null ? "" : s.strip(); }

    @PostMapping("/{code}/delete")
    public String delete(@PathVariable String code, RedirectAttributes ra, Locale locale) {
        if (!faults.remove(code)) {
            flash.error(ra, locale, "faults.last");
        }
        return "redirect:/admin/faults";
    }
}
