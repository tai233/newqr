package com.factory.andon.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "repair_part")
public class RepairPart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "record_id", nullable = false)
    private RepairRecord record;
    @Column(name = "part_code", length = 50)
    private String code;
    @Column(name = "part_name", nullable = false, length = 100)
    private String name;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    protected RepairPart() {}
    public RepairPart(RepairRecord record, String code, String name, BigDecimal quantity) {
        this.record = record;
        this.code = code;
        this.name = name;
        this.quantity = quantity;
    }
    public String getCode() { return code; }
    public String getName() { return name; }
    public BigDecimal getQuantity() { return quantity; }
}
