package com.example.traps;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository repo;

    public PaymentService(PaymentRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void charge() throws InsufficientFundsException {
        Payment payment = new Payment();
        payment.status = "CHARGED";
        repo.save(payment);
        throw new InsufficientFundsException("no funds");  // checked
    }

    @Transactional(rollbackFor = InsufficientFundsException.class)
    public void chargeFixed() throws InsufficientFundsException {
        Payment payment = new Payment();
        payment.status = "CHARGED";
        repo.save(payment);
        throw new InsufficientFundsException("no funds");
    }
}
