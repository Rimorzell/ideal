package com.example.customerportal.service;

import com.example.customerportal.domain.Address;
import com.example.customerportal.domain.Customer;
import com.example.customerportal.domain.CustomerStatus;
import com.example.customerportal.dto.AddressForm;
import com.example.customerportal.dto.CustomerForm;
import com.example.customerportal.exception.NotFoundException;
import com.example.customerportal.repository.CustomerRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for customer management operations.
 */
@Service
public class CustomerService {

    private static final Logger logger = LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository customerRepository;
    private final AuditService auditService;

    public CustomerService(CustomerRepository customerRepository, AuditService auditService) {
        this.customerRepository = customerRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Customer> findAll(String query, CustomerStatus status, Pageable pageable) {
        boolean hasQuery = query != null && !query.trim().isEmpty();
        boolean hasStatus = status != null;

        if (hasQuery && hasStatus) {
            return customerRepository.searchByQueryAndStatus(query.trim(), status, pageable);
        } else if (hasQuery) {
            return customerRepository.searchByQuery(query.trim(), pageable);
        } else if (hasStatus) {
            return customerRepository.findByArchivedFalseAndStatus(status, pageable);
        } else {
            return customerRepository.findByArchivedFalse(pageable);
        }
    }

    @Transactional(readOnly = true)
    public Customer findById(UUID id) {
        return customerRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Customer not found with id: " + id));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Transactional
    public Customer create(CustomerForm form, UUID actorId, String actorUsername) {
        logger.info("Creating customer: {} {}", form.getFirstName(), form.getLastName());

        Customer customer = new Customer();
        mapFormToEntity(form, customer);
        customer = customerRepository.save(customer);

        auditService.logAction(
            actorId,
            actorUsername,
            "CUSTOMER_CREATED",
            "Customer",
            customer.getId(),
            "Customer created: " + customer.getFullName() + " (" + customer.getEmail() + ")"
        );

        return customer;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Transactional
    public Customer update(UUID id, CustomerForm form, UUID actorId, String actorUsername) {
        logger.info("Updating customer: {}", id);

        Customer customer = findById(id);

        if (form.getVersion() != null && !form.getVersion().equals(customer.getVersion())) {
            throw new IllegalStateException(
                "Customer was modified by another user. Please refresh and try again."
            );
        }

        String oldData = buildChangeLog(customer);
        mapFormToEntity(form, customer);
        customer = customerRepository.save(customer);
        String newData = buildChangeLog(customer);

        auditService.logAction(
            actorId,
            actorUsername,
            "CUSTOMER_UPDATED",
            "Customer",
            customer.getId(),
            "Customer updated. Before: " + oldData + " After: " + newData
        );

        return customer;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Transactional
    public void archive(UUID id, UUID actorId, String actorUsername) {
        logger.info("Archiving customer: {}", id);

        Customer customer = findById(id);
        customer.archive();
        customerRepository.save(customer);

        auditService.logAction(
            actorId,
            actorUsername,
            "CUSTOMER_ARCHIVED",
            "Customer",
            customer.getId(),
            "Customer archived: " + customer.getFullName()
        );
    }

    @Transactional(readOnly = true)
    public boolean isEmailTaken(String email, UUID excludeId) {
        if (excludeId != null) {
            return customerRepository.existsByEmailAndIdNot(email, excludeId);
        }
        return customerRepository.existsByEmail(email);
    }

    public CustomerForm toForm(Customer customer) {
        CustomerForm form = new CustomerForm();
        form.setId(customer.getId());
        form.setFirstName(customer.getFirstName());
        form.setLastName(customer.getLastName());
        form.setEmail(customer.getEmail());
        form.setPhone(customer.getPhone());
        form.setStatus(customer.getStatus());
        form.setNotes(customer.getNotes());
        form.setTags(customer.getTags());
        form.setVersion(customer.getVersion());

        for (Address address : customer.getAddresses()) {
            AddressForm af = new AddressForm();
            af.setId(address.getId());
            af.setType(address.getType());
            af.setLine1(address.getLine1());
            af.setLine2(address.getLine2());
            af.setCity(address.getCity());
            af.setZip(address.getZip());
            af.setCountry(address.getCountry());
            form.getAddresses().add(af);
        }

        return form;
    }

    private void mapFormToEntity(CustomerForm form, Customer customer) {
        customer.setFirstName(form.getFirstName().trim());
        customer.setLastName(form.getLastName().trim());
        customer.setEmail(form.getEmail().trim().toLowerCase());
        customer.setPhone(form.getPhone() != null ? form.getPhone().trim() : null);
        customer.setStatus(form.getStatus());
        customer.setNotes(form.getNotes());
        customer.setTags(form.getTags());

        // Clear and re-add addresses
        customer.getAddresses().clear();
        for (AddressForm af : form.getAddresses()) {
            if (af.getLine1() != null && !af.getLine1().trim().isEmpty()) {
                Address address = new Address();
                address.setType(af.getType());
                address.setLine1(af.getLine1().trim());
                address.setLine2(af.getLine2() != null ? af.getLine2().trim() : null);
                address.setCity(af.getCity().trim());
                address.setZip(af.getZip() != null ? af.getZip().trim() : null);
                address.setCountry(af.getCountry().trim());
                customer.addAddress(address);
            }
        }
    }

    private String buildChangeLog(Customer c) {
        return String.format("{name: '%s %s', email: '%s', status: '%s'}",
            c.getFirstName(), c.getLastName(), c.getEmail(), c.getStatus());
    }
}
