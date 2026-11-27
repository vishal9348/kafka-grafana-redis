package com.kafka.kafkalistner;

import com.kafka.dtos.ProductCreatedEvent;
import com.kafka.entity.ProductAudit;
import com.kafka.repo.ProductAuditRepository;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@AllArgsConstructor
public class ProductCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(ProductCreatedListener.class);
    private final ProductAuditRepository auditRepository;

    @KafkaListener(
            topics = "${app.kafka.topic.name}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void onProductCreated(ProductCreatedEvent event) {
        log.info("Received ProductCreatedEvent: {}", event);

        ProductAudit audit = new ProductAudit();
        audit.setProductId(event.id());
        audit.setName(event.name());
        audit.setPrice(event.price());
        audit.setEventTime(event.createdAt());

        auditRepository.save(audit);
    }
}
