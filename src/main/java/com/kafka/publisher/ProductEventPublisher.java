package com.kafka.publisher;

import com.kafka.dtos.ProductCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ProductEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ProductEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public ProductEventPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                                 @Value("${app.kafka.topic.name}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publish(ProductCreatedEvent event) {
        // Use product id as key → guarantees ordering per product
        kafkaTemplate.send(topic, String.valueOf(event.id()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish ProductCreatedEvent for id={}", event.id(), ex);
                    } else {
                        var meta = result.getRecordMetadata();
                        log.info("Published ProductCreatedEvent id={} to {}-{}@{}",
                                event.id(), meta.topic(), meta.partition(), meta.offset());
                    }
                });
    }
}
