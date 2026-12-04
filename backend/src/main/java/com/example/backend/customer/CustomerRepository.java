package com.example.backend.customer;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    List<Customer> findByNameContainingIgnoreCaseOrderByIdAsc(String name);

    @Modifying
    @Query("delete from Customer customer where customer.id = :id")
    int deleteCustomerById(@Param("id") Long id);
}
