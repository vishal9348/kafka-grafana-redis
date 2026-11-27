package com.kafka.repo;

import com.kafka.entity.ProductAudit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductAuditRepository extends JpaRepository<ProductAudit, Long> {
}
