package com.factory.andon.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "repair_record", indexes = @Index(name = "idx_rr_start", columnList = "start_time"))
public class RepairRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "qr_name", nullable = false)
    private AndonDevice device;

    @ManyToOne @JoinColumn(name = "asset_code")
    private AndonAsset asset;

    @ManyToOne(optional = false) @JoinColumn(name = "cause_id", nullable = false)
    private AndonCause cause;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;
    @Column(name = "finish_time", nullable = false)
    private LocalDateTime finishTime;
    @Column(name = "worker_name", nullable = false, length = 100)
    private String workerName;
    @Column(name = "emp_code", nullable = false, length = 30)
    private String empCode;
    @Column(length = 500)
    private String note;
    @Column(name = "fault_type", length = 20)
    private String faultType;
    @Column(length = 500)
    private String symptom;
    @Column(name = "root_cause", length = 500)
    private String rootCause;
    @Column(name = "action_type", length = 20)
    private String actionType;
    @Column(name = "result_status", length = 20)
    private String resultStatus;
    @Column(length = 300)
    private String helpers;
    @Column(name = "accepted_by", length = 100)
    private String acceptedBy;
    @Column(length = 500)
    private String prevention;
    @Column(name = "machine_stopped")
    private Boolean machineStopped;
    @Column(name = "machine_stop_min")
    private Integer machineStopMin;
    @Column(name = "line_stopped")
    private Boolean lineStopped;
    @Column(name = "line_stop_min")
    private Integer lineStopMin;
    @Column(name = "wait_part_min")
    private Integer waitPartMin;
    @Column(name = "affected_workers")
    private Integer affectedWorkers;
    @Column(name = "lost_output")
    private Integer lostOutput;
    @Column(name = "material_cost", precision = 14, scale = 2)
    private BigDecimal materialCost;
    @Column(name = "labor_cost", precision = 14, scale = 2)
    private BigDecimal laborCost;
    @Column(name = "outsource_cost", precision = 14, scale = 2)
    private BigDecimal outsourceCost;
    @OneToMany(mappedBy = "record", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id") @BatchSize(size = 200)
    private List<RepairPart> parts = new ArrayList<>();
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }

    public long getMinutes() { return Duration.between(startTime, finishTime).toMinutes(); }

    public Long getId() { return id; }
    public List<RepairPart> getParts() { return parts; }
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
    public AndonDevice getDevice() { return device; }
    public void setDevice(AndonDevice v) { this.device = v; }
    public AndonAsset getAsset() { return asset; }
    public void setAsset(AndonAsset v) { this.asset = v; }
    public AndonCause getCause() { return cause; }
    public void setCause(AndonCause v) { this.cause = v; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime v) { this.startTime = v; }
    public LocalDateTime getFinishTime() { return finishTime; }
    public void setFinishTime(LocalDateTime v) { this.finishTime = v; }
    public String getWorkerName() { return workerName; }
    public void setWorkerName(String v) { this.workerName = v; }
    public String getEmpCode() { return empCode; }
    public void setEmpCode(String v) { this.empCode = v; }
    public String getNote() { return note; }
    public void setNote(String v) { this.note = v; }
}
