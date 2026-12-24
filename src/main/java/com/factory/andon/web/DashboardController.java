package com.factory.andon.web;

import com.factory.andon.model.AndonDevice;
import com.factory.andon.model.RepairRecord;
import com.factory.andon.repo.DeviceRepository;
import com.factory.andon.repo.RepairRecordRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class DashboardController {
    public static final class Stat {
        private int calls, repairs;
        private long ms, repairMin;

        public int calls() { return calls; }
        public int repairs() { return repairs; }
        public long repairMin() { return repairMin; }
        public double responseMin() { return Math.round(ms / 6000.0) / 10.0; }
        public double avgResponse() { return calls == 0 ? 0 : Math.round(ms / 6000.0 / calls) / 10.0; }
        public double avgRepair() { return repairs == 0 ? 0 : Math.round(repairMin * 10.0 / repairs) / 10.0; }
    }

    private final ZiitecCalls ziitec;
    private final FaultCatalog faults;
    private final DeviceRepository devices;
    private final RepairRecordRepository records;
    private final MessageSource ms;

    public DashboardController(ZiitecCalls ziitec, DeviceRepository devices, RepairRecordRepository records,
                               MessageSource ms, FaultCatalog faults) {
        this.ziitec = ziitec;
        this.devices = devices;
        this.records = records;
        this.ms = ms;
        this.faults = faults;
    }

    @GetMapping("/admin/dashboard")
    public String page(Model model) {
        model.addAttribute("today", LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));
        return "dashboard";
    }

    @GetMapping("/admin/dashboard/data")
    @ResponseBody
    public Map<String, Object> data(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                    Locale locale) {
        if (to == null) to = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        if (from == null) from = to.minusDays(6);
        if (from.isAfter(to)) from = to;
        Map<String, Object> out = new LinkedHashMap<>();

        Set<String> codes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        devices.findAllByOrderByQrNameAsc().stream().filter(AndonDevice::isActive)
            .forEach(d -> codes.add(d.getQrName()));

        Stat total = new Stat();
        Map<Integer, Stat> depts = new TreeMap<>();
        for (int i = 1; i <= 5; i++) depts.put(i, new Stat());
        Map<String, int[]> days = new TreeMap<>(), hours = new TreeMap<>();
        Map<String, Stat> byCode = new TreeMap<>(), byShop = new TreeMap<>(), byLine = new TreeMap<>();

        String lo = from.toString(), hi = to.plusDays(1).toString();

        try {
            for (ZiitecCalls.Call c : ziitec.between(from, to)) {
                if (c.content() == null || c.hour() == null) continue;
                String[] p = c.content().split(",");
                String code = p[0].trim();
                if (!codes.contains(code)) continue;
                if (c.hour().compareTo(lo) < 0 || c.hour().compareTo(hi) >= 0) continue;
                call(total, c.ms());
                for (Stat x : places(code, byCode, byShop, byLine)) call(x, c.ms());
                Integer dept = dept(p[p.length - 1]);
                if (dept != null) {
                    call(depts.get(dept), c.ms());
                    days.computeIfAbsent(c.hour().substring(0, 10), k -> new int[5])[dept - 1]++;
                    hours.computeIfAbsent(c.hour().substring(11, 13), k -> new int[5])[dept - 1]++;
                }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(getClass()).error("Ziitec query failed", e);
            out.put("error", true);
        }

        var list = records.search(from.atStartOfDay(), to.plusDays(1).atStartOfDay(), null, null, null, null, null,
            PageRequest.of(0, 100_000)).getContent();
        Map<String, Integer> fault = new HashMap<>(), action = new HashMap<>(), result = new HashMap<>(), tech = new HashMap<>();
        for (RepairRecord r : list) {
            String code = r.getDevice().getQrName();
            if (!codes.contains(code)) continue;
            long minutes = r.getMinutes();
            repair(total, minutes);
            if (r.getFaultType() != null) fault.merge(faults.name(r.getFaultType()), 1, Integer::sum);
            if (r.getActionType() != null) action.merge(ms.getMessage("action." + r.getActionType(), null, r.getActionType(), locale), 1, Integer::sum);
            if (r.getResultStatus() != null) result.merge(ms.getMessage("result." + r.getResultStatus(), null, r.getResultStatus(), locale), 1, Integer::sum);
            if (r.getWorkerName() != null) tech.merge(r.getWorkerName().trim(), 1, Integer::sum);
            for (Stat x : places(code, byCode, byShop, byLine)) repair(x, minutes);
            Stat d = depts.get(r.getCause().getCauseId());
            if (d != null) repair(d, minutes);
        }

        out.put("fault", fault);
        out.put("action", action);
        out.put("result", result);
        out.put("tech", tech);
        out.put("from", from.toString());
        out.put("to", to.toString());
        out.put("calls", total.calls());
        out.put("avgResponse", total.avgResponse());
        out.put("repairMin", total.repairMin());
        out.put("responseMin", total.responseMin());
        out.put("names", depts.keySet().stream().map(i -> ms.getMessage("cause." + i, null, locale)).toList());
        out.put("deptCalls", depts.values().stream().map(Stat::calls).toList());
        out.put("deptResponse", depts.values().stream().map(Stat::responseMin).toList());
        out.put("days", days);
        out.put("hours", hours);
        out.put("downDevice", down(byCode));
        out.put("downShop", down(byShop));
        out.put("downLine", down(byLine));
        return out;
    }

    private static Map<String, List<Number>> down(Map<String, Stat> m) {
        Map<String, List<Number>> out = new LinkedHashMap<>();
        m.forEach((k, s) -> out.put(k, List.of(s.responseMin(), s.repairMin())));
        return out;
    }

    private static List<Stat> places(String code, Map<String, Stat> byCode,
                                     Map<String, Stat> byShop, Map<String, Stat> byLine) {
        var p = Workshops.place(code);
        List<Stat> out = new ArrayList<>(List.of(at(byCode, code.toUpperCase()), at(byShop, p.shop())));
        if (p.line() != null) out.add(at(byLine, p.line()));
        return out;
    }

    private static Stat at(Map<String, Stat> m, String key) { return m.computeIfAbsent(key, k -> new Stat()); }

    private static void call(Stat s, long millis) { s.calls++; s.ms += millis; }

    private static void repair(Stat s, long min) { s.repairs++; s.repairMin += min; }

    static Integer dept(String s) {
        if (s.contains("工務") || s.contains("工务")) return 1;
        if (s.contains("水蜘蛛")) return 3;
        if (s.contains("品保") || s.contains("质检")) return 4;
        if (s.contains("班")) return 2;
        if (s.contains("技轉") || s.contains("技转")) return 5;
        return null;
    }
}
