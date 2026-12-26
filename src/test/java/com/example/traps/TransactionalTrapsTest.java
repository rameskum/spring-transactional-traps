package com.example.traps;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.UnexpectedRollbackException;

@SpringBootTest
class TransactionalTrapsTest {
    @Autowired OrderService orderService;
    @Autowired PaymentService paymentService;
    @Autowired ReadOnlyService readOnlyService;
    @Autowired CustomerService customerService;
    @Autowired OrderRepository orders;
    @Autowired AuditLogRepository audits;
    @Autowired PaymentRepository payments;
    @Autowired CustomerRepository customers;
    @Autowired EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void emptyTables() {
        orders.deleteAllInBatch();
        customers.deleteAllInBatch();
        audits.deleteAllInBatch();
        payments.deleteAllInBatch();
    }

    @Test
    void trap1_selfInvocationIgnoresRequiresNew() {
        assertThrows(IllegalStateException.class, orderService::placeOrderSelfInvoked);
        assertEquals(0, orders.count(), "order rolled back");
        assertEquals(0, audits.count(), "audit rolled back too — REQUIRES_NEW never ran");
    }

    @Test
    void fix1_separateBeanRequiresNewSurvives() {
        assertThrows(IllegalStateException.class, orderService::placeOrderFixed);
        assertEquals(0, orders.count(), "order rolled back");
        assertEquals(1, audits.count(), "audit committed in its own transaction");
    }

    @Test
    void trap2_checkedExceptionCommits() {
        assertThrows(InsufficientFundsException.class, paymentService::charge);
        assertEquals(1, payments.count(), "payment committed despite the failure");
    }

    @Test
    void fix2_rollbackForCheckedException() {
        assertThrows(InsufficientFundsException.class, paymentService::chargeFixed);
        assertEquals(0, payments.count(), "payment rolled back");
    }

    @Test
    void trap3_caughtInnerFailureStillExplodes() {
        assertThrows(UnexpectedRollbackException.class, orderService::placeOrderCatchInner);
        assertEquals(0, orders.count(), "nothing committed");
    }

    @Test
    void fix3_requiresNewIsolatesInnerFailure() {
        assertDoesNotThrow(orderService::placeOrderCatchInnerFixed);
        assertEquals(1, orders.count(), "order committed");
        assertEquals(0, audits.count(), "audit rolled back on its own");
    }

    @Test
    void trap4_readOnlyDropsUpdateWithoutFlush() {
        Payment seeded = new Payment();
        seeded.status = "PENDING";
        seeded = payments.save(seeded);
        readOnlyService.updateWithoutFlush(seeded.id, "SHOULD-NOT-STICK");
        assertEquals("PENDING", payments.findById(seeded.id).orElseThrow().status,
                "update vanished, no error raised");
    }

    @Test
    void trap4b_evenExplicitFlushCannotSaveIt() {
        Payment seeded = new Payment();
        seeded.status = "PENDING";
        seeded = payments.save(seeded);
        readOnlyService.updateWithFlush(seeded.id, "STILL-NOT-SAVED");
        assertEquals("PENDING", payments.findById(seeded.id).orElseThrow().status,
                "entities load read-only in a readOnly tx; flush finds nothing dirty");
    }

    @Test
    void trap4c_identityInsertFiresEvenInReadOnly() {
        readOnlyService.insertWithoutFlush();
        assertEquals(1, payments.count(),
                "IDENTITY insert fires on persist(), readOnly cannot drop it");
    }

    @Test
    void trap5_lazyLoadingIsNPlusOne() {
        seedCustomers(3, 2);
        Statistics statistics = stats();
        var items = customerService.listAllOrderItemsLazy();
        assertEquals(6, items.size());
        assertEquals(4, statistics.getPrepareStatementCount(),
                "1 statement for customers + 1 per customer for orders");
    }

    @Test
    void fix5_fetchJoinIsOneQuery() {
        seedCustomers(3, 2);
        Statistics statistics = stats();
        var items = customerService.listAllOrderItemsFetchJoin();
        assertEquals(6, items.size());
        assertEquals(1, statistics.getPrepareStatementCount(), "single statement");
    }

    private void seedCustomers(int customerCount, int ordersEach) {
        for (int i = 0; i < customerCount; i++) {
            Customer customer = new Customer();
            for (int j = 0; j < ordersEach; j++) {
                Order order = new Order();
                order.item = "item-" + i + "-" + j;
                order.customer = customer;
                customer.orders.add(order);
            }
            customers.save(customer);
        }
    }

    private Statistics stats() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        return statistics;
    }
}
