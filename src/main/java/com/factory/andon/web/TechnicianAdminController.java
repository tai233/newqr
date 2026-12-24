package com.factory.andon.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import com.factory.andon.model.Technician;
import com.factory.andon.repo.TechnicianRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/technicians")
public class TechnicianAdminController {
    private static final Pattern CODE = Pattern.compile("^[A-Za-z0-9._-]{1,30}$");
    private static final int NAME_MIN = 2, NAME_MAX = 100;

    private final TechnicianRepository technicians;
    private final Flash flash;

    public TechnicianAdminController(TechnicianRepository technicians, Flash flash) {
        this.technicians = technicians;
        this.flash = flash;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, HttpServletRequest req,
                       @RequestParam(required = false) String q, Model model) {
        String kw = Text.blankToNull(q);
        List<Technician> all = technicians.findAllByOrderByFullNameAsc();
        List<Technician> shown = kw == null ? all : technicians.search(kw);
        var pg = Paging.of(shown, page, req);
        model.addAttribute("pg", pg);
        model.addAttribute("items", pg.items());
        model.addAttribute("total", all.size());
        model.addAttribute("q", kw);
        return "technicians";
    }

    @PostMapping
    public String add(@RequestParam(required = false) String empCode,
                      @RequestParam(required = false) String fullName,
                      @RequestParam(required = false) String department,
                      @RequestParam(required = false) String jobTitle,
                      RedirectAttributes ra, Locale locale) {
        String err = save(new Technician(), empCode, fullName, department, jobTitle);
        if (err != null) {
            flash.error(ra, locale, err);
        } else {
            flash.ok(ra, locale, "tech.added");
        }
        return "redirect:/admin/technicians";
    }

    @PostMapping("/bulk")
    public String bulk(@RequestParam(required = false) String lines, RedirectAttributes ra, Locale locale) {
        int added = 0;
        List<String> skipped = new ArrayList<>();
        for (String row : Text.rows(lines)) {
            String[] parts = Arrays.copyOf(row.split("[,;\\t]", 4), 4);
            String code = parts[0].trim();
            if (save(new Technician(), code, parts[1], parts[2], parts[3]) == null) {
                added++;
            } else {
                skipped.add(Text.truncate(code, 30));
            }
        }
        flash.bulk(ra, locale, "tech.bulk", added, skipped);
        return "redirect:/admin/technicians";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes ra, Locale locale) {
        Technician t = technicians.findById(id).orElse(null);
        if (t == null) {
            flash.error(ra, locale, "tech.err.notfound");
            return "redirect:/admin/technicians";
        }
        model.addAttribute("t", t);
        return "technician-edit";
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                         @RequestParam(required = false) String empCode,
                         @RequestParam(required = false) String fullName,
                         @RequestParam(required = false) String department,
                         @RequestParam(required = false) String jobTitle,
                         RedirectAttributes ra, Locale locale) {
        Technician t = technicians.findById(id).orElse(null);
        if (t == null) {
            flash.error(ra, locale, "tech.err.notfound");
            return "redirect:/admin/technicians";
        }
        String err = save(t, empCode, fullName, department, jobTitle);
        if (err != null) {
            flash.error(ra, locale, err);
            return "redirect:/admin/technicians/" + id + "/edit";
        }
        flash.ok(ra, locale, "tech.updated");
        return "redirect:/admin/technicians";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra, Locale locale) {
        Technician t = technicians.findById(id).orElse(null);
        if (t == null) {
            flash.error(ra, locale, "tech.err.notfound");
        } else {
            technicians.delete(t);
            flash.ok(ra, locale, "tech.deleted");
        }
        return "redirect:/admin/technicians";
    }

    private String save(Technician t, String empCode, String fullName, String department, String jobTitle) {
        String code = empCode == null ? null : empCode.strip();
        String name = cleanName(fullName);
        String dept = Text.blankToNull(cleanName(department));
        String job = Text.blankToNull(cleanName(jobTitle));
        String err = check(code, name, dept, job, t.getId());
        if (err != null) return err;
        t.setEmpCode(code);
        t.setFullName(name);
        t.setDepartment(dept);
        t.setJobTitle(job);
        try {
            technicians.saveAndFlush(t);
            return null;
        } catch (DataIntegrityViolationException ex) {
            return "tech.err.exists";
        }
    }

    private String check(String code, String name, String dept, String job, Long selfId) {
        if (code == null || !CODE.matcher(code).matches()) return "tech.err.code";
        if (name == null || name.length() < NAME_MIN || name.length() > NAME_MAX) return "tech.err.name";
        if (dept == null || job == null) return "tech.err.required";
        if (dept.length() > NAME_MAX || job.length() > NAME_MAX) return "tech.err.long";
        boolean taken = technicians.findByEmpCodeIgnoreCase(code)
            .filter(o -> !o.getId().equals(selfId)).isPresent();
        return taken ? "tech.err.exists" : null;
    }

    private static String cleanName(String s) {
        return s == null ? null : s.strip().replaceAll("\\s+", " ");
    }
}
