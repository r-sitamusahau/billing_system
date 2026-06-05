package com.utility.billing.repository;

import com.utility.billing.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * JPA repository for Customer entity persistence and queries.
 */
@Repository
public interface CustomerRepository extends JpaRepository<Customer, String> {

    boolean existsByNationalId(String nationalId);

    boolean existsByEmail(String email);

    Optional<Customer> findByLinkedUserId(String linkedUserId);

    Optional<Customer> findByEmail(String email);

    @Query("SELECT c FROM Customer c WHERE LOWER(c.fullName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(c.nationalId) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%'))")
    Page<Customer> search(@Param("q") String query, Pageable pageable);
}
