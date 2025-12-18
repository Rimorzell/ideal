package com.example.customerportal.repository;

import com.example.customerportal.domain.Customer;
import com.example.customerportal.domain.CustomerStatus;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository for Customer entity operations.
 */
@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Page<Customer> findByArchivedFalse(Pageable pageable);

    Page<Customer> findByArchivedFalseAndStatus(CustomerStatus status, Pageable pageable);

    @Query("SELECT c FROM Customer c WHERE c.archived = false " +
           "AND (LOWER(c.firstName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(c.email) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Customer> searchByQuery(@Param("query") String query, Pageable pageable);

    @Query("SELECT c FROM Customer c WHERE c.archived = false " +
           "AND c.status = :status " +
           "AND (LOWER(c.firstName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(c.email) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Customer> searchByQueryAndStatus(@Param("query") String query,
                                          @Param("status") CustomerStatus status,
                                          Pageable pageable);

    boolean existsByEmail(String email);

    @Query("SELECT COUNT(c) > 0 FROM Customer c WHERE c.email = :email AND c.id != :id")
    boolean existsByEmailAndIdNot(@Param("email") String email, @Param("id") UUID id);
}
