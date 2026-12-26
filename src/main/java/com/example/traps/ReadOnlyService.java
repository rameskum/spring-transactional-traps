package com.example.traps;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReadOnlyService {
    private final PaymentRepository repo;

    @PersistenceContext
    private EntityManager entityManager;

    public ReadOnlyService(PaymentRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public void updateWithoutFlush(Long id, String newStatus) {
        Payment payment = repo.findById(id).orElseThrow();
        payment.status = newStatus;
    }

    @Transactional(readOnly = true)
    public void updateWithFlush(Long id, String newStatus) {
        Payment payment = repo.findById(id).orElseThrow();
        payment.status = newStatus;
        entityManager.flush();
    }

    @Transactional(readOnly = true)
    public void insertWithoutFlush() {
        Payment payment = new Payment();
        payment.status = "INSERTED-DESPITE-READONLY";
        repo.save(payment);
    }
}
