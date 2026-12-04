package com.example.backend.customer;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public List<CustomerResponse> list() {
        return repository.findAll(Sort.by("id")).stream()
                .map(CustomerResponse::new)
                .toList();
    }

    public List<CustomerResponse> searchByName(String name) {
        return repository.findByNameContainingIgnoreCaseOrderByIdAsc(name).stream()
                .map(CustomerResponse::new)
                .toList();
    }

    public CustomerResponse create(CustomerRequest request) {
        Customer customer = new Customer(request.getName(), request.getEmail(), request.getPhone());
        return new CustomerResponse(repository.saveAndFlush(customer));
    }

    @Transactional
    public Optional<CustomerResponse> update(Long id, CustomerRequest request) {
        return repository.findById(id).map(customer -> {
            customer.updateDetails(request.getName(), request.getEmail(), request.getPhone());
            repository.flush();
            return new CustomerResponse(customer);
        });
    }

    @Transactional
    public boolean delete(Long id) {
        return repository.deleteCustomerById(id) > 0;
    }
}
