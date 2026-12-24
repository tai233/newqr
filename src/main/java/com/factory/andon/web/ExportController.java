package com.factory.andon.web;

import java.util.Arrays;
import com.factory.andon.model.AndonAsset;
import com.factory.andon.model.AndonCause;
import com.factory.andon.model.AndonDevice;
import com.factory.andon.model.RepairRecord;
import com.factory.andon.model.Technician;
import com.factory.andon.repo.AssetRepository;
import com.factory.andon.repo.DeviceRepository;
import com.factory.andon.repo.RepairRecordRepository;
import com.factory.andon.repo.TechnicianRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/export")
public class ExportController {
    private static final int MAX_ROWS = 100_000;
    private static final int MAX_QR = 1000;

    private final RepairRecordRepository records;
    private final DeviceRepository devices;
    private final AssetRepository assets;
    private final TechnicianRepository technicians;
    private final MessageSource ms;
    private final FaultCatalog faults;
    @Value("${app.base-url}") private String baseUrl;
    @Value("${app.admin-base-url:${app.base-url}}") private String adminBaseUrl;

    public ExportController(RepairRecordRepository records, DeviceRepository devices, AssetRepository assets,
                            TechnicianRepository technicians, MessageSource ms, FaultCatalog faults) {
        this.records = records;
        this.devices = devices;
        this.assets = assets;
        this.technicians = technicians;
        this.ms = ms;
        this.faults = faults;
    }

    @GetMapping("/records")
    public ResponseEntity<byte[]> records(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String qr,
            @RequestParam(required = false) String asset,
            @RequestParam(required = false) Integer cause,
            @RequestParam(required = false) String worker,
            @RequestParam(required = false) String emp,
            Locale locale) {
        var dFrom = from == null ? null : from.atStartOfDay();
        var dTo = to == null ? null : to.plusDays(1).atStartOfDay();
        Pageable limit = PageRequest.of(0, MAX_ROWS);
        List<RepairRecord> rows = records.search(dFrom, dTo, Text.blankToNull(qr), Text.blankToNull(asset), cause, Text.blankToNull(worker), Text.blankToNull(emp), limit)
            .getContent();

        Map<String, Technician> byCode = technicians.mapByCode();

        XlsxExport.Sheet sheet = new XlsxExport.Sheet(msg("exp.sheet.data", locale),
            headers(locale, "admin.col.id", "admin.col.andon", "admin.col.asset", "admin.col.cause",
                "admin.col.scan", "admin.col.finish", "exp.col.minutes", "admin.col.worker", "admin.col.emp",
                "admin.col.dept", "admin.col.job", "admin.col.note", "rec.faultType", "rec.symptom",
                "rec.rootCause", "rec.action", "rec.result", "rec.machineStopped", "rec.machineStopMin",
                "rec.lineStopped", "rec.lineStopMin", "rec.waitPartMin", "rec.affected", "rec.lostOutput",
                "rec.helpers", "rec.acceptedBy", "rec.prevention", "rec.materialCost", "rec.laborCost",
                "rec.outsourceCost", "exp.col.photos"),
            8, 14, 16, 18, 18, 18, 16, 26, 14, 20, 20, 40, 16, 40, 40, 16, 18, 14, 18, 14, 18, 18, 18, 18, 30, 24, 40, 16, 16, 16, 50);
        XlsxExport.Sheet parts = new XlsxExport.Sheet(msg("exp.sheet.parts", locale),
            headers(locale, "admin.col.id", "admin.col.asset", "part.code", "part.name", "part.qty"),
            8, 18, 18, 36, 12);
        for (RepairRecord r : rows) {
            String assetCode = r.getAsset() == null ? null : r.getAsset().getAssetCode();
            r.getParts().forEach(p -> parts.add(r.getId(), assetCode,
                p.getCode(), p.getName(), p.getQuantity()));
            Technician t = byCode.get(r.getEmpCode().toLowerCase(Locale.ROOT));
            AndonCause c = r.getCause();
            sheet.add(r.getId(), r.getDevice().getQrName(), assetCode,
                ms.getMessage("cause." + c.getCauseId(), null, c.getCauseName(), locale),
                r.getStartTime(), r.getFinishTime(), r.getMinutes(), r.getWorkerName(), r.getEmpCode(),
                t == null ? null : t.getDepartment(), t == null ? null : t.getJobTitle(), r.getNote(),
                faults.name(r.getFaultType()),
                r.getSymptom(),
                r.getRootCause(),
                opt("action", r.getActionType(), locale),
                opt("result", r.getResultStatus(), locale),
                yesNo(r.getMachineStopped(), locale),
                r.getMachineStopMin(),
                yesNo(r.getLineStopped(), locale),
                r.getLineStopMin(),
                r.getWaitPartMin(),
                r.getAffectedWorkers(),
                r.getLostOutput(),
                r.getHelpers(),
                r.getAcceptedBy(),
                r.getPrevention(),
                r.getMaterialCost(),
                r.getLaborCost(),
                r.getOutsourceCost(),
                adminBaseUrl.replaceAll("/+$", "") + "/admin/records/" + r.getId());
        }
        return XlsxExport.response("repair-data", sheet, parts);
    }

    @GetMapping("/devices")
    public ResponseEntity<byte[]> devices(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) String status,
                                          Locale locale) {
        Map<String, List<AndonAsset>> byQr = DeviceController.byDevice(assets.findAllWithDevice());
        List<AndonDevice> shown = DeviceController.select(devices.findAllByOrderByQrNameAsc(), byQr, q, status);

        XlsxExport.Sheet andon = new XlsxExport.Sheet(msg("exp.sheet.andon", locale),
            headers(locale, "dev.col.name", "dev.col.status", "exp.col.assetcount", "dev.col.link", "dev.col.note"),
            18, 14, 16, 60, 40);
        XlsxExport.Sheet assetSheet = new XlsxExport.Sheet(msg("exp.sheet.assets", locale),
            headers(locale, "admin.col.asset", "admin.col.andon", "dev.col.status", "dev.col.note"),
            18, 18, 14, 40);
        for (AndonDevice d : shown) {
            List<AndonAsset> list = byQr.getOrDefault(d.getQrName(), List.of());
            andon.add(d.getQrName(), msg(d.isActive() ? "dev.active" : "dev.inactive", locale), list.size(),
                QrCodes.link(baseUrl, d.getQrName(), null), d.getNote());
            list.stream().sorted(Comparator.comparing(AndonAsset::getAssetCode))
                .forEach(a -> assetSheet.add(a.getAssetCode(), d.getQrName(),
                    msg(a.isActive() ? "dev.active" : "dev.inactive", locale), a.getNote()));
        }
        return XlsxExport.response("andon-qr", andon, assetSheet);
    }

    @GetMapping("/qr")
    public ResponseEntity<byte[]> qr(@RequestParam(required = false) String q,
                                     @RequestParam(required = false) String status,
                                     @RequestParam(defaultValue = "andon") String mode,
                                     @RequestParam(required = false) String only,
                                     Locale locale) {
        Map<String, List<AndonAsset>> byQr = DeviceController.byDevice(assets.findAllWithDevice());
        List<AndonDevice> shown = DeviceController.select(devices.findAllByOrderByQrNameAsc(), byQr, q, status);
        boolean wantAndon = !"assets".equals(mode);
        boolean wantAssets = "assets".equals(mode) || "all".equals(mode);
        String one = Text.blankToNull(only);

        List<QrXlsx.Item> items = new ArrayList<>();
        for (AndonDevice d : shown) {
            if (!d.isActive() || (one != null && !one.equals(d.getQrName()))) continue;
            if (wantAndon) {
                items.add(new QrXlsx.Item(d.getQrName(), null, d.getNote(), QrCodes.link(baseUrl, d.getQrName(), null),
                    d.getQrName(), d.getNote()));
            }
            if (wantAssets) {
                byQr.getOrDefault(d.getQrName(), List.of()).stream()
                    .filter(AndonAsset::isActive)
                    .sorted(Comparator.comparing(AndonAsset::getAssetCode))
                    .forEach(a -> items.add(new QrXlsx.Item(d.getQrName(), a.getAssetCode(), a.getNote(),
                        QrCodes.link(baseUrl, d.getQrName(), a.getAssetCode()),
                        a.getAssetCode(), ms.getMessage("qrx.label.andon", new Object[]{d.getQrName()}, locale))));
            }
            if (items.size() >= MAX_QR) break;
        }
        List<QrXlsx.Item> capped = items.size() > MAX_QR ? items.subList(0, MAX_QR) : items;
        return QrXlsx.response("andon-qr-labels", capped, msg("qrx.sheet.labels", locale), msg("qrx.sheet.list", locale),
            headers(locale, "qrx.col.no", "dev.col.name", "admin.col.asset", "dev.col.note", "dev.col.link", "qrx.col.qr"));
    }

    @GetMapping("/technicians")
    public ResponseEntity<byte[]> technicians(@RequestParam(required = false) String q, Locale locale) {
        String kw = Text.blankToNull(q);
        List<Technician> rows = kw == null ? technicians.findAllByOrderByFullNameAsc() : technicians.search(kw);

        XlsxExport.Sheet sheet = new XlsxExport.Sheet(msg("exp.sheet.tech", locale),
            headers(locale, "admin.col.id", "tech.code", "tech.name", "tech.dept", "tech.job"),
            8, 16, 30, 22, 22);
        for (Technician t : rows) sheet.add(t.getId(), t.getEmpCode(), t.getFullName(), t.getDepartment(), t.getJobTitle());
        return XlsxExport.response("technicians", sheet);
    }

    private String opt(String group, String code, Locale locale) {
        return code == null ? null : ms.getMessage(group + "." + code, null, code, locale);
    }

    private String yesNo(Boolean v, Locale locale) {
        return v == null ? null : msg(v ? "yes" : "no", locale);
    }

    private String msg(String key, Locale locale) {
        return ms.getMessage(key, null, locale);
    }

    private List<String> headers(Locale locale, String... keys) {
        return Arrays.stream(keys).map(k -> msg(k, locale)).toList();
    }
}
