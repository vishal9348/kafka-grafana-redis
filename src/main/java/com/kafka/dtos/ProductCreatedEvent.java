package com.kafka.dtos;

import com.kafka.entity.Product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductCreatedEvent(
        Long id,
        String name,
        BigDecimal price,
        Instant createdAt
) {
    public static ProductCreatedEvent from(Product p) {
        return new ProductCreatedEvent(p.getId(), p.getName(), p.getPrice(), p.getCreatedAt());
    }
}
