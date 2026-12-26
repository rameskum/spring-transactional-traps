package com.example.traps;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final AuditService auditService;
    private final OrderRepository orders;
    private final AuditLogRepository audits;

    public OrderService(AuditService auditService, OrderRepository orders, AuditLogRepository audits) {
        this.auditService = auditService;
        this.orders = orders;
        this.audits = audits;
    }

    @Transactional
    public void placeOrderSelfInvoked() {
        saveOrder("laptop");
        saveAudit("order placed");          // this.saveAudit(...)
        throw new IllegalStateException("payment failed");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveAudit(String message) {
        AuditLog log = new AuditLog();
        log.message = message;
        audits.save(log);
    }

    @Transactional
    public void placeOrderFixed() {
        saveOrder("laptop");
        auditService.saveAudit("order placed");   // crosses the proxy now
        throw new IllegalStateException("payment failed");
    }

    @Transactional
    public void placeOrderCatchInner() {
        saveOrder("laptop");
        try {
            auditService.saveAuditRequiredAndFail("audit");  // REQUIRED, separate bean
        } catch (RuntimeException e) {
            // "handled" — or so it looks
        }
    }

    @Transactional
    public void placeOrderCatchInnerFixed() {
        saveOrder("laptop");
        try {
            auditService.saveAuditAndFail("audit");
        } catch (RuntimeException e) {
            // audit rolled back on its own; the order still commits
        }
    }

    private void saveOrder(String item) {
        Order order = new Order();
        order.item = item;
        orders.save(order);
    }
}
