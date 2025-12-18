package com.example.customerportal.repository;

import com.example.customerportal.domain.Address;
import com.example.customerportal.domain.AddressType;
import com.example.customerportal.domain.Customer;
import com.example.customerportal.domain.CustomerStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class CustomerRepositoryIT {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private CustomerRepository customerRepository;

    private Customer activeCustomer;
    private Customer archivedCustomer;

    @BeforeEach
    void setUp() {
        activeCustomer = new Customer();
        activeCustomer.setFirstName("John");
        activeCustomer.setLastName("Doe");
        activeCustomer.setEmail("john@example.com");
        activeCustomer.setStatus(CustomerStatus.ACTIVE);
        activeCustomer.setArchived(false);
        activeCustomer.setCreatedAt(Instant.now());
        activeCustomer.setUpdatedAt(Instant.now());
        entityManager.persist(activeCustomer);

        archivedCustomer = new Customer();
        archivedCustomer.setFirstName("Jane");
        archivedCustomer.setLastName("Smith");
        archivedCustomer.setEmail("jane@example.com");
        archivedCustomer.setStatus(CustomerStatus.ARCHIVED);
        archivedCustomer.setArchived(true);
        archivedCustomer.setArchivedAt(Instant.now());
        archivedCustomer.setCreatedAt(Instant.now());
        archivedCustomer.setUpdatedAt(Instant.now());
        entityManager.persist(archivedCustomer);

        entityManager.flush();
    }

    @Test
    void findByArchivedFalse_returnsOnlyNonArchivedCustomers() {
        Page<Customer> result = customerRepository.findByArchivedFalse(PageRequest.of(0, 10));

        assertThat(result.getContent())
            .hasSize(1)
            .extracting(Customer::getFirstName)
            .containsExactly("John");
    }

    @Test
    void findByArchivedFalseAndStatus_filtersByStatus() {
        Customer leadCustomer = new Customer();
        leadCustomer.setFirstName("Bob");
        leadCustomer.setLastName("Wilson");
        leadCustomer.setEmail("bob@example.com");
        leadCustomer.setStatus(CustomerStatus.LEAD);
        leadCustomer.setArchived(false);
        leadCustomer.setCreatedAt(Instant.now());
        leadCustomer.setUpdatedAt(Instant.now());
        entityManager.persist(leadCustomer);
        entityManager.flush();

        Page<Customer> result = customerRepository.findByArchivedFalseAndStatus(
            CustomerStatus.ACTIVE, PageRequest.of(0, 10));

        assertThat(result.getContent())
            .hasSize(1)
            .extracting(Customer::getFirstName)
            .containsExactly("John");
    }

    @Test
    void searchByQuery_findsCustomersByFirstName() {
        Page<Customer> result = customerRepository.searchByQuery("John", PageRequest.of(0, 10));

        assertThat(result.getContent())
            .hasSize(1)
            .extracting(Customer::getEmail)
            .containsExactly("john@example.com");
    }

    @Test
    void searchByQuery_findsCustomersByLastName() {
        Page<Customer> result = customerRepository.searchByQuery("Doe", PageRequest.of(0, 10));

        assertThat(result.getContent())
            .hasSize(1)
            .extracting(Customer::getEmail)
            .containsExactly("john@example.com");
    }

    @Test
    void searchByQuery_findsCustomersByEmail() {
        Page<Customer> result = customerRepository.searchByQuery("john@", PageRequest.of(0, 10));

        assertThat(result.getContent())
            .hasSize(1)
            .extracting(Customer::getFirstName)
            .containsExactly("John");
    }

    @Test
    void searchByQuery_caseInsensitive() {
        Page<Customer> result = customerRepository.searchByQuery("JOHN", PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void searchByQueryAndStatus_filtersByBoth() {
        Page<Customer> result = customerRepository.searchByQueryAndStatus(
            "John", CustomerStatus.ACTIVE, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);

        Page<Customer> noResult = customerRepository.searchByQueryAndStatus(
            "John", CustomerStatus.LEAD, PageRequest.of(0, 10));

        assertThat(noResult.getContent()).isEmpty();
    }

    @Test
    void existsByEmail_returnsTrueForExistingEmail() {
        boolean exists = customerRepository.existsByEmail("john@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    void existsByEmail_returnsFalseForNonExistingEmail() {
        boolean exists = customerRepository.existsByEmail("nonexistent@example.com");

        assertThat(exists).isFalse();
    }

    @Test
    void existsByEmailAndIdNot_excludesSpecifiedId() {
        boolean exists = customerRepository.existsByEmailAndIdNot(
            "john@example.com", activeCustomer.getId());

        assertThat(exists).isFalse();

        boolean existsOther = customerRepository.existsByEmailAndIdNot(
            "john@example.com", archivedCustomer.getId());

        assertThat(existsOther).isTrue();
    }

    @Test
    void customer_withAddresses_savesBothEntities() {
        Customer customer = new Customer();
        customer.setFirstName("Test");
        customer.setLastName("Customer");
        customer.setEmail("test@example.com");
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setCreatedAt(Instant.now());
        customer.setUpdatedAt(Instant.now());

        Address address = new Address();
        address.setType(AddressType.HOME);
        address.setLine1("123 Main St");
        address.setCity("Springfield");
        address.setCountry("USA");
        customer.addAddress(address);

        entityManager.persist(customer);
        entityManager.flush();
        entityManager.clear();

        Customer found = customerRepository.findById(customer.getId()).orElseThrow();

        assertThat(found.getAddresses()).hasSize(1);
        assertThat(found.getAddresses().get(0).getLine1()).isEqualTo("123 Main St");
    }

    @Test
    void customer_versionIsIncrementedOnUpdate() {
        assertThat(activeCustomer.getVersion()).isEqualTo(0L);

        activeCustomer.setFirstName("Updated");
        entityManager.persist(activeCustomer);
        entityManager.flush();

        Customer found = customerRepository.findById(activeCustomer.getId()).orElseThrow();
        assertThat(found.getVersion()).isEqualTo(1L);
    }
}
