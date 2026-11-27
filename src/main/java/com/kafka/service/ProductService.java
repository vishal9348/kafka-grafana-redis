package com.kafka.service;

import com.kafka.dtos.ProductCreatedEvent;
import com.kafka.entity.Product;
import com.kafka.publisher.ProductEventPublisher;
import com.kafka.repo.ProductRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@AllArgsConstructor
public class ProductService {

    private final ProductRepository repository;
    private final ProductEventPublisher publisher;


    @Transactional
    public Product create(Product input) {
        Product saved = repository.save(input);

        // Publish only after the DB transaction commits successfully
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publisher.publish(ProductCreatedEvent.from(saved));
                }
            });
        } else {
            publisher.publish(ProductCreatedEvent.from(saved));
        }

        return saved;
    }
}
