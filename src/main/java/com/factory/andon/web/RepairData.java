package com.factory.andon.web;

import com.factory.andon.dto.RepairForm;
import com.factory.andon.model.RepairOptions;
import com.factory.andon.model.RepairPart;
import com.factory.andon.model.RepairRecord;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

final class RepairData {
    private static final int MAX_PARTS = 20;

    private RepairData() {}

    static void options(Model model, List<String> faultTypes) {
        model.addAttribute("faultTypes", faultTypes);
        model.addAttribute("actions", RepairOptions.ACTIONS);
        model.addAttribute("results", RepairOptions.RESULTS);
    }

    static void ensurePartLine(RepairForm f) {
        if (f.getParts().isEmpty()) f.getParts().add(new RepairForm.PartLine());
    }

    static void validate(RepairForm f, BindingResult br, boolean strict, List<String> faultTypes) {
        oneOf(br, "faultType", f.getFaultType(), faultTypes);
        oneOf(br, "actionType", f.getActionType(), RepairOptions.ACTIONS);
        oneOf(br, "resultStatus", f.getResultStatus(), RepairOptions.RESULTS);
        if (strict) {
            if (Boolean.TRUE.equals(f.getMachineStopped())) positive(br, "machineStopMin", f.getMachineStopMin());
            if (Boolean.TRUE.equals(f.getLineStopped())) {
                positive(br, "lineStopMin", f.getLineStopMin());
                positive(br, "affectedWorkers", f.getAffectedWorkers());
            }
        }
        List<RepairForm.PartLine> lines = filled(f);
        boolean bad = lines.size() > MAX_PARTS || lines.stream().anyMatch(p -> p.getName() == null
            || p.getName().length() > 100 || (p.getCode() != null && p.getCode().length() > 50)
            || p.getQuantity() == null || p.getQuantity().signum() <= 0
            || p.getQuantity().compareTo(new BigDecimal("99999999")) > 0);
        if (bad) br.rejectValue("parts", "err.part.invalid", "Invalid spare part line.");
        if (strict && "REPLACE".equals(f.getActionType()) && lines.isEmpty()) {
            br.rejectValue("parts", "err.part.required", "Enter the replaced parts.");
        }
    }

    static void apply(RepairForm f, RepairRecord r, boolean withCost) {
        r.setWorkerName(f.getWorkerName());
        r.setEmpCode(f.getEmpCode());
        r.setNote(f.getNote());
        r.setFaultType(f.getFaultType());
        r.setSymptom(f.getSymptom());
        r.setRootCause(f.getRootCause());
        r.setActionType(f.getActionType());
        r.setResultStatus(f.getResultStatus());
        r.setHelpers(f.getHelpers());
        r.setAcceptedBy(f.getAcceptedBy());
        r.setPrevention(f.getPrevention());
        r.setMachineStopped(f.getMachineStopped());
        r.setLineStopped(f.getLineStopped());
        r.setWaitPartMin(f.getWaitPartMin());
        r.setLostOutput(f.getLostOutput());
        boolean machine = Boolean.TRUE.equals(f.getMachineStopped());
        boolean line = Boolean.TRUE.equals(f.getLineStopped());
        r.setMachineStopMin(machine ? f.getMachineStopMin() : null);
        r.setLineStopMin(line ? f.getLineStopMin() : null);
        r.setAffectedWorkers(line ? f.getAffectedWorkers() : null);
        if (withCost) {
            r.setMaterialCost(f.getMaterialCost());
            r.setLaborCost(f.getLaborCost());
            r.setOutsourceCost(f.getOutsourceCost());
        }
        r.getParts().clear();
        for (RepairForm.PartLine p : filled(f)) {
            r.getParts().add(new RepairPart(r, p.getCode(), p.getName(), p.getQuantity()));
        }
    }

    static void load(RepairRecord r, RepairForm f) {
        f.setWorkerName(r.getWorkerName());
        f.setEmpCode(r.getEmpCode());
        f.setNote(r.getNote());
        f.setFaultType(r.getFaultType());
        f.setSymptom(r.getSymptom());
        f.setRootCause(r.getRootCause());
        f.setActionType(r.getActionType());
        f.setResultStatus(r.getResultStatus());
        f.setHelpers(r.getHelpers());
        f.setAcceptedBy(r.getAcceptedBy());
        f.setPrevention(r.getPrevention());
        f.setMachineStopped(r.getMachineStopped());
        f.setMachineStopMin(r.getMachineStopMin());
        f.setLineStopped(r.getLineStopped());
        f.setLineStopMin(r.getLineStopMin());
        f.setWaitPartMin(r.getWaitPartMin());
        f.setAffectedWorkers(r.getAffectedWorkers());
        f.setLostOutput(r.getLostOutput());
        f.setMaterialCost(r.getMaterialCost());
        f.setLaborCost(r.getLaborCost());
        f.setOutsourceCost(r.getOutsourceCost());
        for (RepairPart p : r.getParts()) {
            RepairForm.PartLine line = new RepairForm.PartLine();
            line.setCode(p.getCode());
            line.setName(p.getName());
            line.setQuantity(p.getQuantity());
            f.getParts().add(line);
        }
    }

    private static List<RepairForm.PartLine> filled(RepairForm f) {
        return f.getParts().stream()
            .filter(p -> p.getCode() != null || p.getName() != null || p.getQuantity() != null)
            .toList();
    }

    private static void oneOf(BindingResult br, String field, String value, List<String> allowed) {
        if (value != null && !allowed.contains(value)) br.rejectValue(field, "err.option.invalid", "Invalid value.");
    }

    private static void positive(BindingResult br, String field, Integer v) {
        if (v == null || v <= 0) br.rejectValue(field, "err.positive", "Enter a number greater than 0.");
    }
}
