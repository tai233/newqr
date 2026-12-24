package com.factory.andon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "repair_draft")
public class RepairDraft {
    @Id @Column(length = 32)
    private String token;
    @Column(name = "qr_name", nullable = false, length = 50)
    private String qrName;
    @Column(name = "asset_code", length = 50)
    private String assetCode;
    @Column(nullable = false, length = 50)
    private String username;
    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected RepairDraft() {}
    public RepairDraft(String token, String qrName, String assetCode, String username,
                       LocalDateTime startTime, LocalDateTime createdAt) {
        this.token = token;
        this.qrName = qrName;
        this.assetCode = assetCode;
        this.username = username;
        this.startTime = startTime;
        this.createdAt = createdAt;
    }
    public String getToken() { return token; }
    public String getQrName() { return qrName; }
    public String getAssetCode() { return assetCode; }
    public String getUsername() { return username; }
    public LocalDateTime getStartTime() { return startTime; }
}
