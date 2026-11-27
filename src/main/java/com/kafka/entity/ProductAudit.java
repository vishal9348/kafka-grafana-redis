package com.kafka.entity;

/**
 * here data will store whenever message will publish consumer will store the data here
 */

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product_audit")
@Data
public class ProductAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Instant eventTime;

    @Column(nullable = false, updatable = false)
    private Instant receivedAt;

    @PrePersist
    void onCreate() { this.receivedAt = Instant.now(); }
}
