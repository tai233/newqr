package com.factory.andon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "repair_photo")
public class RepairPhoto {
    public static final String BEFORE = "BEFORE";
    public static final String AFTER = "AFTER";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "record_id")
    private Long recordId;
    @Column(name = "draft_token", length = 32)
    private String draftToken;
    @Column(nullable = false, length = 10)
    private String phase;
    @Column(name = "file_name", nullable = false, length = 100)
    private String fileName;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected RepairPhoto() {}
    public RepairPhoto(String draftToken, String phase, String fileName, LocalDateTime createdAt) {
        this.draftToken = draftToken;
        this.phase = phase;
        this.fileName = fileName;
        this.createdAt = createdAt;
    }
    public Long getId() { return id; }
    public Long getRecordId() { return recordId; }
    public String getDraftToken() { return draftToken; }
    public String getPhase() { return phase; }
    public String getFileName() { return fileName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void attachTo(Long id) { this.recordId = id; this.draftToken = null; }
}
