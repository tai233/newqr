package com.factory.andon.web;

import com.factory.andon.model.RepairPhoto;
import com.factory.andon.dto.RepairForm;
import com.factory.andon.model.AndonAsset;
import com.factory.andon.model.AndonCause;
import com.factory.andon.model.AndonDevice;
import com.factory.andon.model.RepairRecord;
import com.factory.andon.repo.AssetRepository;
import com.factory.andon.repo.CauseRepository;
import com.factory.andon.repo.DeviceRepository;
import com.factory.andon.repo.PhotoRepository;
import com.factory.andon.repo.RepairRecordRepository;
import com.factory.andon.repo.TechnicianRepository;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final RepairRecordRepository records;
    private final DeviceRepository devices;
    private final AssetRepository assets;
    private final CauseRepository causes;
    private final TechnicianRepository technicians;
    private final Flash flash;
    private final FaultCatalog faults;
    private final PhotoRepository photos;
    private final RepairService service;

    public AdminController(RepairRecordRepository records, DeviceRepository devices, AssetRepository assets,
                           CauseRepository causes, TechnicianRepository technicians, Flash flash,
                           PhotoRepository photos, RepairService service, FaultCatalog faults) {
        this.photos = photos;
        this.service = service;
        this.flash = flash;
        this.faults = faults;
        this.records = records;
        this.devices = devices;
        this.assets = assets;
        this.causes = causes;
        this.technicians = technicians;
    }

    @GetMapping
    public String list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(required = false) String qr,
                       @RequestParam(required = false) String asset,
                       @RequestParam(required = false) Integer cause,
                       @RequestParam(required = false) String worker,
                       @RequestParam(required = false) String emp,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        String q = Text.blankToNull(qr);
        String a = Text.blankToNull(asset);
        String w = Text.blankToNull(worker);
        String e = Text.blankToNull(emp);
        var dFrom = from == null ? null : from.atStartOfDay();
        var dTo = to == null ? null : to.plusDays(1).atStartOfDay();
        Page<RepairRecord> p = records.search(dFrom, dTo, q, a, cause, w, e, PageRequest.of(Math.max(page, 0), Paging.PER_PAGE));
        if (p.getTotalPages() > 0 && p.getNumber() >= p.getTotalPages()) {
            p = records.search(dFrom, dTo, q, a, cause, w, e, PageRequest.of(p.getTotalPages() - 1, Paging.PER_PAGE));
        }
        model.addAttribute("techByCode", technicians.mapByCode());
        Map<Long, Long> photoCount = new HashMap<>();
        if (!p.isEmpty()) {
            photos.findByRecordIdInOrderById(p.getContent().stream().map(RepairRecord::getId).toList())
                .forEach(x -> photoCount.merge(x.getRecordId(), 1L, Long::sum));
        }
        model.addAttribute("photoCount", photoCount);
        model.addAttribute("page", p);
        model.addAttribute("pageFrom", Math.max(0, p.getNumber() - 2));
        model.addAttribute("pageTo", Math.max(0, Math.min(p.getTotalPages() - 1, p.getNumber() + 2)));
        model.addAttribute("causes", causes.findAllByOrderBySortOrderAsc());
        model.addAttribute("deviceNames", devices.findAllByOrderByQrNameAsc());
        model.addAttribute("assetCodes", assets.findAllWithDevice());
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("qr", q);
        model.addAttribute("asset", a);
        model.addAttribute("cause", cause);
        model.addAttribute("worker", w);
        model.addAttribute("emp", e);
        return "admin";
    }

    @PostMapping("/records/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra, Locale locale) {
        if (records.existsById(id)) service.deleteRecord(id);
        flash.ok(ra, locale, "admin.deleted");
        return "redirect:/admin";
    }

    @GetMapping("/records/{id:[0-9]+}")
    public String view(@PathVariable Long id, Model model, RedirectAttributes ra, Locale locale) {
        RepairRecord r = records.findById(id).orElse(null);
        if (r == null) return notFound(ra, locale);
        var shots = photos.findByRecordIdOrderById(id);
        model.addAttribute("r", r);
        model.addAttribute("before", RepairService.ofPhase(shots, RepairPhoto.BEFORE));
        model.addAttribute("after", RepairService.ofPhase(shots, RepairPhoto.AFTER));
        return "record-view";
    }

    @GetMapping("/records/new")
    public String newRecord(Model model) {
        RepairForm f = new RepairForm();
        RepairData.ensurePartLine(f);
        model.addAttribute("form", f);
        fillEdit(model);
        return "record-edit";
    }

    @GetMapping("/records/{id}/edit")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes ra, Locale locale) {
        RepairRecord r = records.findById(id).orElse(null);
        if (r == null) return notFound(ra, locale);
        RepairForm f = new RepairForm();
        f.setId(r.getId());
        f.setQrName(r.getDevice().getQrName());
        f.setAssetCode(r.getAsset() == null ? null : r.getAsset().getAssetCode());
        f.setCauseId(r.getCause().getCauseId());
        f.setStart(r.getStartTime());
        f.setFinish(r.getFinishTime());
        RepairData.load(r, f);
        RepairData.ensurePartLine(f);
        model.addAttribute("form", f);
        fillEdit(model);
        return "record-edit";
    }

    @PostMapping("/records")
    public String save(@Valid @ModelAttribute("form") RepairForm form, BindingResult br,
                       Model model, Authentication auth, RedirectAttributes ra, Locale locale) {
        AndonDevice dev = form.getQrName() == null ? null : devices.findById(form.getQrName()).orElse(null);
        if (dev == null) br.rejectValue("qrName", "err.qr.invalid", "Invalid Andon name.");
        if (form.getStart() == null) br.rejectValue("start", "err.start.required", "Scan time is required.");
        AndonAsset asset = null;
        String assetCode = form.getAssetCode();
        if (assetCode != null && !assetCode.isBlank()) {
            asset = assets.findById(assetCode).orElse(null);
            if (asset == null || (dev != null && !asset.getDevice().getQrName().equals(dev.getQrName()))) {
                br.rejectValue("assetCode", "err.asset.invalid", "Invalid asset code.");
            }
        }
        AndonCause cause = form.getCauseId() == null ? null : causes.findById(form.getCauseId()).orElse(null);
        if (form.getCauseId() != null && cause == null) br.rejectValue("causeId", "err.cause.invalid", "Invalid department.");
        if (form.getStart() != null && form.getFinish() != null && form.getFinish().isBefore(form.getStart())) {
            br.rejectValue("finish", "err.finish.beforeStart", "Finish time is before scan time.");
        }
        RepairData.validate(form, br, false, faults.allCodes());
        if (br.hasErrors()) {
            RepairData.ensurePartLine(form);
            fillEdit(model);
            return "record-edit";
        }
        RepairRecord r = form.getId() == null ? new RepairRecord() : records.findById(form.getId()).orElse(null);
        if (r == null) return notFound(ra, locale);
        r.setDevice(dev);
        r.setAsset(asset);
        r.setCause(cause);
        r.setStartTime(form.getStart().withSecond(0).withNano(0));
        r.setFinishTime(form.getFinish().withSecond(0).withNano(0));
        RepairData.apply(form, r, true);
        records.save(r);
        flash.ok(ra, locale, "admin.saved");
        return "redirect:/admin";
    }

    private String notFound(RedirectAttributes ra, Locale locale) {
        flash.error(ra, locale, "admin.notfound");
        return "redirect:/admin";
    }

    private void fillEdit(Model model) {
        RepairData.options(model, faults.allCodes());
        model.addAttribute("devices", devices.findAllByOrderByQrNameAsc());
        model.addAttribute("assets", assets.findAllWithDevice());
        model.addAttribute("causes", causes.findAllByOrderBySortOrderAsc());
    }
}
