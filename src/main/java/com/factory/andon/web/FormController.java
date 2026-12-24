package com.factory.andon.web;

import java.util.Objects;
import com.factory.andon.dto.RepairForm;
import com.factory.andon.model.AndonAsset;
import com.factory.andon.model.AndonCause;
import com.factory.andon.model.AndonDevice;
import com.factory.andon.model.RepairDraft;
import com.factory.andon.model.RepairPhoto;
import com.factory.andon.repo.DraftRepository;
import com.factory.andon.repo.PhotoRepository;
import com.factory.andon.model.RepairRecord;
import com.factory.andon.repo.AssetRepository;
import com.factory.andon.repo.CauseRepository;
import com.factory.andon.repo.DeviceRepository;
import com.factory.andon.repo.RepairRecordRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.groups.Default;
import java.io.IOException;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class FormController {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Pattern QR = Pattern.compile("^[A-Za-z0-9_-]{1,50}$");
    private static final Pattern ASSET = Pattern.compile("^[A-Za-z0-9._-]{1,50}$");
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public record ScanCtx(String qr, String asset, LocalDateTime start) implements Serializable {}

    private record AssetChoice(String code, List<AndonAsset> options) {}

    static class LruMap extends LinkedHashMap<String, ScanCtx> {
        private static final long serialVersionUID = 1L;
        @Override protected boolean removeEldestEntry(Map.Entry<String, ScanCtx> e) { return size() > 20; }
    }

    private final DeviceRepository devices;
    private final AssetRepository assets;
    private final CauseRepository causes;
    private final RepairRecordRepository records;
    private final MessageSource ms;
    private final DraftRepository drafts;
    private final PhotoRepository photos;
    private final PhotoStore store;
    private final RepairService service;
    private final FaultCatalog faults;
    private static final int MAX_PHOTOS = 3;

    public FormController(DeviceRepository devices, AssetRepository assets, CauseRepository causes,
                          RepairRecordRepository records, MessageSource ms, DraftRepository drafts,
                          PhotoRepository photos, PhotoStore store, RepairService service,
                          FaultCatalog faults) {
        this.drafts = drafts;
        this.photos = photos;
        this.store = store;
        this.service = service;
        this.faults = faults;
        this.ms = ms;
        this.devices = devices;
        this.assets = assets;
        this.causes = causes;
        this.records = records;
    }

    @GetMapping("/form")
    public String show(@RequestParam(required = false) String qr,
                       @RequestParam(required = false) String asset,
                       @RequestParam(required = false) String saved,
                       @RequestParam(required = false) String ft,
                       @RequestParam(required = false) String fresh,
                       HttpSession session, Model model, Locale locale, Authentication auth) {
        if (saved != null) {
            return msg(model, locale, "msg.saved.title", "msg.saved.text", "ok");
        }
        if (ft != null) {
            ScanCtx ctx = context(ft, session, auth);
            AndonDevice dev = ctx == null ? null : devices.findByQrNameAndActiveTrue(ctx.qr()).orElse(null);
            if (dev == null) {
                return msg(model, locale, "msg.expired.title", "msg.expired.text", "err");
            }
            if (ctx.asset() != null && activeAsset(ctx.asset(), dev) == null) {
                return msg(model, locale, "msg.asset.invalid.title", "msg.asset.off.text", "err");
            }
            return newForm(model, ctx, ft);
        }
        if (qr == null || !QR.matcher(qr).matches()) {
            return msg(model, locale, "msg.qr.invalid.title", "msg.qr.invalid.text", "err");
        }
        AndonDevice dev = devices.findByQrNameAndActiveTrue(qr).orElse(null);
        if (dev == null) {
            return msg(model, locale, "msg.qr.notfound.title", "msg.qr.notfound.text", "err");
        }
        String assetCode = null;
        if (asset != null && !asset.isBlank()) {
            if (!ASSET.matcher(asset).matches()) {
                return msg(model, locale, "msg.asset.invalid.title", "msg.asset.invalid.text", "err");
            }
            AndonAsset a = activeAsset(asset, dev);
            if (a == null) {
                return msg(model, locale, "msg.asset.invalid.title", "msg.asset.notfound.text", "err");
            }
            assetCode = a.getAssetCode();
        }
        LocalDateTime now = LocalDateTime.now(ZONE).withSecond(0).withNano(0);
        if (fresh == null) {
            String scanned = assetCode;
            RepairDraft open = drafts.findByUsernameAndQrNameAndStartTimeAfterOrderByStartTimeDesc(
                    auth.getName(), dev.getQrName(), now.minusHours(24)).stream()
                .filter(d -> Objects.equals(d.getAssetCode(), scanned))
                .findFirst().orElse(null);
            if (open != null) return "redirect:/form?ft=" + open.getToken();
        }
        String newFt = UUID.randomUUID().toString().replace("-", "");
        ScanCtx ctx = new ScanCtx(dev.getQrName(), assetCode, now);
        forms(session).put(newFt, ctx);
        return newForm(model, ctx, newFt);
    }

    @PostMapping("/form")
    public String save(@Validated({Default.class, RepairForm.Scan.class}) @ModelAttribute("form") RepairForm form, BindingResult br,
                       HttpSession session, Model model, Authentication auth, Locale locale) {
        ScanCtx ctx = context(form.getFt(), session, auth);
        if (ctx == null) {
            return msg(model, locale, "msg.expired.title", "msg.expired.text", "err");
        }
        AndonDevice dev = devices.findByQrNameAndActiveTrue(ctx.qr()).orElse(null);
        if (dev == null) {
            return msg(model, locale, "msg.qr.notfound.title", "msg.qr.off.text", "err");
        }
        AndonAsset asset = null;
        if (ctx.asset() != null) {
            asset = activeAsset(ctx.asset(), dev);
            if (asset == null) {
                return msg(model, locale, "msg.asset.invalid.title", "msg.asset.off.text", "err");
            }
        } else {
            AssetChoice choice = resolveAsset(ctx);
            if (choice.code() != null) {
                asset = assets.findById(choice.code()).orElse(null);
            } else if (!choice.options().isEmpty()) {
                String picked = form.getAssetCode();
                if (picked == null || picked.isBlank()) {
                    br.rejectValue("assetCode", "err.asset.required", "Please select the asset code.");
                } else {
                    asset = choice.options().stream().filter(x -> x.getAssetCode().equals(picked)).findFirst().orElse(null);
                    if (asset == null) br.rejectValue("assetCode", "err.asset.invalid", "Invalid asset code.");
                }
            }
        }
        LocalDateTime finish = form.getFinish();
        if (finish != null) {
            if (finish.isBefore(ctx.start())) {
                br.rejectValue("finish", "err.finish.beforeScan", "Finish time is before scan time.");
            } else if (finish.isAfter(LocalDateTime.now(ZONE).plusMinutes(5))) {
                br.rejectValue("finish", "err.finish.future", "Finish time is in the future.");
            }
        }
        AndonCause cause = form.getCauseId() == null ? null : causes.findById(form.getCauseId()).orElse(null);
        if (form.getCauseId() != null && cause == null) {
            br.rejectValue("causeId", "err.cause.invalid", "Invalid department.");
        }
        RepairData.validate(form, br, true, faults.codesFor(form.getCauseId()));
        List<RepairPhoto> shots = photos.findByDraftTokenOrderById(form.getFt());
        if (!RepairService.has(shots, RepairPhoto.BEFORE)) br.rejectValue("ft", "err.photo.before", "Before photo is required.");
        if (!RepairService.has(shots, RepairPhoto.AFTER)) br.rejectValue("ft", "err.photo.after", "After photo is required.");
        if (br.hasErrors()) {
            fill(model, ctx, form.getFt(), form);
            return "form";
        }

        RepairRecord r = new RepairRecord();
        r.setDevice(dev);
        r.setAsset(asset);
        r.setCause(cause);
        r.setStartTime(ctx.start());
        r.setFinishTime(finish.withSecond(0).withNano(0));
        RepairData.apply(form, r, false);
        if (!service.submit(form.getFt(), r)) {
            return msg(model, locale, "msg.expired.title", "msg.expired.text", "err");
        }

        forms(session).remove(form.getFt());
        return "redirect:/form?saved=1";
    }

    @PostMapping("/form/photo")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> upload(@RequestParam String ft, @RequestParam String phase,
                                                      @RequestParam MultipartFile file, HttpSession session,
                                                      Authentication auth, Locale locale) throws IOException {
        ScanCtx ctx = context(ft, session, auth);
        if (ctx == null || devices.findByQrNameAndActiveTrue(ctx.qr()).isEmpty()) {
            return fail("msg.expired.text", locale);
        }
        if (!RepairPhoto.BEFORE.equals(phase) && !RepairPhoto.AFTER.equals(phase)) {
            return fail("err.option.invalid", locale);
        }
        List<RepairPhoto> shots = photos.findByDraftTokenOrderById(ft);
        if (RepairPhoto.AFTER.equals(phase) && !RepairService.has(shots, RepairPhoto.BEFORE)) {
            return fail("err.photo.order", locale);
        }
        if (RepairService.ofPhase(shots, phase).size() >= MAX_PHOTOS) {
            return fail("err.photo.max", locale);
        }
        String name = store.save(file.getBytes());
        if (name == null) return fail("err.photo.type", locale);
        LocalDateTime now = LocalDateTime.now(ZONE);
        if (!drafts.existsById(ft)) {
            service.purge(now);
            drafts.save(new RepairDraft(ft, ctx.qr(), ctx.asset(), auth.getName(), ctx.start(), now));
        }
        RepairPhoto p = photos.save(new RepairPhoto(ft, phase, name, now));
        return ResponseEntity.ok(Map.of("id", p.getId()));
    }

    @PostMapping("/form/photo/{id}/delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> remove(@PathVariable Long id, @RequestParam String ft,
                                                      HttpSession session, Authentication auth, Locale locale) {
        RepairPhoto p = photos.findById(id).orElse(null);
        if (context(ft, session, auth) == null || p == null || !ft.equals(p.getDraftToken())) {
            return fail("msg.expired.text", locale);
        }
        photos.delete(p);
        store.delete(p.getFileName());
        return ResponseEntity.ok(Map.of("id", id));
    }

    private ResponseEntity<Map<String, Object>> fail(String key, Locale locale) {
        return ResponseEntity.badRequest().body(Map.of("error", ms.getMessage(key, null, locale)));
    }

    private ScanCtx context(String ft, HttpSession session, Authentication auth) {
        if (ft == null) return null;
        RepairDraft d = drafts.findById(ft).orElse(null);
        if (d == null) return forms(session).get(ft);
        return d.getUsername().equals(auth.getName())
            ? new ScanCtx(d.getQrName(), d.getAssetCode(), d.getStartTime()) : null;
    }

    private AndonAsset activeAsset(String code, AndonDevice dev) {
        return assets.findById(code)
            .filter(a -> a.isActive() && a.getDevice().getQrName().equals(dev.getQrName()))
            .orElse(null);
    }

    private AssetChoice resolveAsset(ScanCtx ctx) {
        if (ctx.asset() != null) return new AssetChoice(ctx.asset(), List.of());
        List<AndonAsset> opts = assets.findByDeviceQrNameAndActiveTrueOrderByAssetCodeAsc(ctx.qr());
        if (opts.size() == 1) return new AssetChoice(opts.get(0).getAssetCode(), List.of());
        return new AssetChoice(null, opts);
    }

    private String newForm(Model model, ScanCtx ctx, String ft) {
        RepairForm form = new RepairForm();
        form.setFt(ft);
        fill(model, ctx, ft, form);
        model.addAttribute("form", form);
        return "form";
    }

    private void fill(Model model, ScanCtx ctx, String ft, RepairForm form) {
        List<RepairPhoto> shots = photos.findByDraftTokenOrderById(ft);
        model.addAttribute("before", RepairService.ofPhase(shots, RepairPhoto.BEFORE));
        model.addAttribute("after", RepairService.ofPhase(shots, RepairPhoto.AFTER));
        model.addAttribute("resumed", !shots.isEmpty());
        model.addAttribute("freshUrl", "/form?fresh=1&qr=" + ctx.qr() + (ctx.asset() == null ? "" : "&asset=" + ctx.asset()));
        RepairData.ensurePartLine(form);
        RepairData.options(model, faults.activeCodes());
        AssetChoice choice = resolveAsset(ctx);
        model.addAttribute("qrName", ctx.qr());
        model.addAttribute("assetCode", choice.code());
        model.addAttribute("assetOptions", choice.options());
        model.addAttribute("currentUrl", "/form?ft=" + ft);
        model.addAttribute("startText", ctx.start().format(SHOW));
        model.addAttribute("causes", causes.findAllByOrderBySortOrderAsc());
    }

    private String msg(Model model, Locale locale, String titleKey, String textKey, String type) {
        model.addAttribute("title", ms.getMessage(titleKey, null, locale));
        model.addAttribute("text", ms.getMessage(textKey, null, locale));
        model.addAttribute("type", type);
        return "message";
    }

    private Map<String, ScanCtx> forms(HttpSession session) {
        Object o = session.getAttribute("forms");
        if (o instanceof LruMap m) return m;
        LruMap m = new LruMap();
        session.setAttribute("forms", m);
        return m;
    }
}
