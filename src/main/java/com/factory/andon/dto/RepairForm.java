package com.factory.andon.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

public class RepairForm {
    public interface Scan {}

    public static class PartLine {
        private String code;
        private String name;
        private BigDecimal quantity;
        public String getCode() { return code; }
        public void setCode(String v) { this.code = v; }
        public String getName() { return name; }
        public void setName(String v) { this.name = v; }
        public BigDecimal getQuantity() { return quantity; }
        public void setQuantity(BigDecimal v) { this.quantity = v; }
    }

    private List<PartLine> parts = new ArrayList<>();
    private String ft;
    private Long id;
    private String qrName;
    private String assetCode;
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime start;

    @NotNull(message = "{valid.cause.required}")
    private Integer causeId;

    @NotBlank(message = "{valid.worker.required}")
    @Size(min = 2, max = 100, message = "{valid.worker.size}")
    private String workerName;

    @NotBlank(message = "{valid.emp.required}")
    @Pattern(regexp = "[A-Za-z0-9._-]{1,30}", message = "{valid.emp.pattern}")
    private String empCode;

    @NotNull(message = "{valid.finish.required}")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime finish;

    @Size(max = 500, message = "{valid.note.size}")
    private String note;

    @NotBlank(groups = RepairForm.Scan.class, message = "{valid.required}")
    private String faultType;
    @NotBlank(groups = RepairForm.Scan.class, message = "{valid.required}")
    @Size(max = 500, message = "{valid.text.size}")
    private String symptom;
    @NotBlank(groups = RepairForm.Scan.class, message = "{valid.required}")
    @Size(max = 500, message = "{valid.text.size}")
    private String rootCause;
    @NotBlank(groups = RepairForm.Scan.class, message = "{valid.required}")
    private String actionType;
    @NotBlank(groups = RepairForm.Scan.class, message = "{valid.required}")
    private String resultStatus;
    @Size(max = 300, message = "{valid.text.size}")
    private String helpers;
    @Size(max = 100, message = "{valid.text.size}")
    private String acceptedBy;
    @Size(max = 500, message = "{valid.text.size}")
    private String prevention;
    @NotNull(groups = RepairForm.Scan.class, message = "{valid.required}")
    private Boolean machineStopped;
    @Min(value = 0, message = "{valid.number}") @Max(value = 1000000, message = "{valid.number}")
    private Integer machineStopMin;
    @NotNull(groups = RepairForm.Scan.class, message = "{valid.required}")
    private Boolean lineStopped;
    @Min(value = 0, message = "{valid.number}") @Max(value = 1000000, message = "{valid.number}")
    private Integer lineStopMin;
    @Min(value = 0, message = "{valid.number}") @Max(value = 1000000, message = "{valid.number}")
    private Integer waitPartMin;
    @Min(value = 0, message = "{valid.number}") @Max(value = 1000000, message = "{valid.number}")
    private Integer affectedWorkers;
    @Min(value = 0, message = "{valid.number}") @Max(value = 1000000, message = "{valid.number}")
    private Integer lostOutput;
    @DecimalMin(value = "0", message = "{valid.number}") @Digits(integer = 12, fraction = 2, message = "{valid.number}")
    private BigDecimal materialCost;
    @DecimalMin(value = "0", message = "{valid.number}") @Digits(integer = 12, fraction = 2, message = "{valid.number}")
    private BigDecimal laborCost;
    @DecimalMin(value = "0", message = "{valid.number}") @Digits(integer = 12, fraction = 2, message = "{valid.number}")
    private BigDecimal outsourceCost;

    public List<PartLine> getParts() { return parts; }
    public void setParts(List<PartLine> v) { this.parts = v; }
    public String getFaultType() { return faultType; }
    public void setFaultType(String v) { this.faultType = v; }
    public String getSymptom() { return symptom; }
    public void setSymptom(String v) { this.symptom = v; }
    public String getRootCause() { return rootCause; }
    public void setRootCause(String v) { this.rootCause = v; }
    public String getActionType() { return actionType; }
    public void setActionType(String v) { this.actionType = v; }
    public String getResultStatus() { return resultStatus; }
    public void setResultStatus(String v) { this.resultStatus = v; }
    public String getHelpers() { return helpers; }
    public void setHelpers(String v) { this.helpers = v; }
    public String getAcceptedBy() { return acceptedBy; }
    public void setAcceptedBy(String v) { this.acceptedBy = v; }
    public String getPrevention() { return prevention; }
    public void setPrevention(String v) { this.prevention = v; }
    public Boolean getMachineStopped() { return machineStopped; }
    public void setMachineStopped(Boolean v) { this.machineStopped = v; }
    public Integer getMachineStopMin() { return machineStopMin; }
    public void setMachineStopMin(Integer v) { this.machineStopMin = v; }
    public Boolean getLineStopped() { return lineStopped; }
    public void setLineStopped(Boolean v) { this.lineStopped = v; }
    public Integer getLineStopMin() { return lineStopMin; }
    public void setLineStopMin(Integer v) { this.lineStopMin = v; }
    public Integer getWaitPartMin() { return waitPartMin; }
    public void setWaitPartMin(Integer v) { this.waitPartMin = v; }
    public Integer getAffectedWorkers() { return affectedWorkers; }
    public void setAffectedWorkers(Integer v) { this.affectedWorkers = v; }
    public Integer getLostOutput() { return lostOutput; }
    public void setLostOutput(Integer v) { this.lostOutput = v; }
    public BigDecimal getMaterialCost() { return materialCost; }
    public void setMaterialCost(BigDecimal v) { this.materialCost = v; }
    public BigDecimal getLaborCost() { return laborCost; }
    public void setLaborCost(BigDecimal v) { this.laborCost = v; }
    public BigDecimal getOutsourceCost() { return outsourceCost; }
    public void setOutsourceCost(BigDecimal v) { this.outsourceCost = v; }
    public String getFt() { return ft; }
    public void setFt(String v) { this.ft = v; }
    public Long getId() { return id; }
    public void setId(Long v) { this.id = v; }
    public String getQrName() { return qrName; }
    public void setQrName(String v) { this.qrName = v; }
    public String getAssetCode() { return assetCode; }
    public void setAssetCode(String v) { this.assetCode = v; }
    public LocalDateTime getStart() { return start; }
    public void setStart(LocalDateTime v) { this.start = v; }
    public Integer getCauseId() { return causeId; }
    public void setCauseId(Integer v) { this.causeId = v; }
    public String getWorkerName() { return workerName; }
    public void setWorkerName(String v) { this.workerName = v; }
    public String getEmpCode() { return empCode; }
    public void setEmpCode(String v) { this.empCode = v; }
    public LocalDateTime getFinish() { return finish; }
    public void setFinish(LocalDateTime v) { this.finish = v; }
    public String getNote() { return note; }
    public void setNote(String v) { this.note = v; }

}
