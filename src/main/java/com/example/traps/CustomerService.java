package com.example.traps;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {
    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    @Transactional(readOnly = true)
    public List<String> listAllOrderItemsLazy() {
        return customers.findAll().stream()
                .flatMap(c -> c.orders.stream())
                .map(o -> o.item)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> listAllOrderItemsFetchJoin() {
        return customers.findAllWithOrders().stream()
                .flatMap(c -> c.orders.stream())
                .map(o -> o.item)
                .toList();
    }
}
