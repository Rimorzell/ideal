package com.example.customerportal.service;

import com.example.customerportal.domain.Customer;
import com.example.customerportal.domain.CustomerStatus;
import com.example.customerportal.dto.CustomerForm;
import com.example.customerportal.exception.NotFoundException;
import com.example.customerportal.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private CustomerService customerService;

    private Customer testCustomer;
    private CustomerForm testForm;
    private UUID testId;
    private UUID actorId;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        actorId = UUID.randomUUID();

        testCustomer = new Customer();
        testCustomer.setId(testId);
        testCustomer.setFirstName("John");
        testCustomer.setLastName("Doe");
        testCustomer.setEmail("john@example.com");
        testCustomer.setStatus(CustomerStatus.ACTIVE);
        testCustomer.setVersion(0L);

        testForm = new CustomerForm();
        testForm.setFirstName("John");
        testForm.setLastName("Doe");
        testForm.setEmail("john@example.com");
        testForm.setStatus(CustomerStatus.ACTIVE);
    }

    @Test
    void findById_existingCustomer_returnsCustomer() {
        when(customerRepository.findById(testId)).thenReturn(Optional.of(testCustomer));

        Customer result = customerService.findById(testId);

        assertThat(result).isEqualTo(testCustomer);
    }

    @Test
    void findById_nonExistingCustomer_throwsNotFoundException() {
        when(customerRepository.findById(testId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.findById(testId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining(testId.toString());
    }

    @Test
    void findAll_noFilters_returnsNonArchivedCustomers() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Customer> expectedPage = new PageImpl<>(List.of(testCustomer));
        when(customerRepository.findByArchivedFalse(pageable)).thenReturn(expectedPage);

        Page<Customer> result = customerService.findAll(null, null, pageable);

        assertThat(result.getContent()).containsExactly(testCustomer);
    }

    @Test
    void findAll_withQuery_searchesByQuery() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Customer> expectedPage = new PageImpl<>(List.of(testCustomer));
        when(customerRepository.searchByQuery("john", pageable)).thenReturn(expectedPage);

        Page<Customer> result = customerService.findAll("john", null, pageable);

        assertThat(result.getContent()).containsExactly(testCustomer);
    }

    @Test
    void findAll_withStatus_filtersByStatus() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Customer> expectedPage = new PageImpl<>(List.of(testCustomer));
        when(customerRepository.findByArchivedFalseAndStatus(CustomerStatus.ACTIVE, pageable))
            .thenReturn(expectedPage);

        Page<Customer> result = customerService.findAll(null, CustomerStatus.ACTIVE, pageable);

        assertThat(result.getContent()).containsExactly(testCustomer);
    }

    @Test
    void findAll_withQueryAndStatus_searchesByBoth() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Customer> expectedPage = new PageImpl<>(List.of(testCustomer));
        when(customerRepository.searchByQueryAndStatus("john", CustomerStatus.ACTIVE, pageable))
            .thenReturn(expectedPage);

        Page<Customer> result = customerService.findAll("john", CustomerStatus.ACTIVE, pageable);

        assertThat(result.getContent()).containsExactly(testCustomer);
    }

    @Test
    void create_validForm_savesAndAudits() {
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(testId);
            return c;
        });

        Customer result = customerService.create(testForm, actorId, "admin");

        assertThat(result.getFirstName()).isEqualTo("John");
        assertThat(result.getLastName()).isEqualTo("Doe");
        assertThat(result.getEmail()).isEqualTo("john@example.com");

        verify(auditService).logAction(
            eq(actorId),
            eq("admin"),
            eq("CUSTOMER_CREATED"),
            eq("Customer"),
            any(UUID.class),
            any(String.class)
        );
    }

    @Test
    void update_validForm_updatesAndAudits() {
        testForm.setVersion(0L);
        testForm.setFirstName("Jane");
        when(customerRepository.findById(testId)).thenReturn(Optional.of(testCustomer));
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.update(testId, testForm, actorId, "admin");

        assertThat(result.getFirstName()).isEqualTo("Jane");
        verify(auditService).logAction(
            eq(actorId),
            eq("admin"),
            eq("CUSTOMER_UPDATED"),
            eq("Customer"),
            eq(testId),
            any(String.class)
        );
    }

    @Test
    void update_versionMismatch_throwsIllegalStateException() {
        testForm.setVersion(1L);
        testCustomer.setVersion(0L);
        when(customerRepository.findById(testId)).thenReturn(Optional.of(testCustomer));

        assertThatThrownBy(() -> customerService.update(testId, testForm, actorId, "admin"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("modified by another user");
    }

    @Test
    void archive_existingCustomer_archivesAndAudits() {
        when(customerRepository.findById(testId)).thenReturn(Optional.of(testCustomer));
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        customerService.archive(testId, actorId, "admin");

        ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(captor.capture());

        Customer saved = captor.getValue();
        assertThat(saved.isArchived()).isTrue();
        assertThat(saved.getArchivedAt()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(CustomerStatus.ARCHIVED);

        verify(auditService).logAction(
            eq(actorId),
            eq("admin"),
            eq("CUSTOMER_ARCHIVED"),
            eq("Customer"),
            eq(testId),
            any(String.class)
        );
    }

    @Test
    void isEmailTaken_noExcludeId_checksRepository() {
        when(customerRepository.existsByEmail("test@example.com")).thenReturn(true);

        boolean result = customerService.isEmailTaken("test@example.com", null);

        assertThat(result).isTrue();
    }

    @Test
    void isEmailTaken_withExcludeId_checksRepositoryWithExclusion() {
        when(customerRepository.existsByEmailAndIdNot("test@example.com", testId)).thenReturn(false);

        boolean result = customerService.isEmailTaken("test@example.com", testId);

        assertThat(result).isFalse();
    }

    @Test
    void toForm_convertsEntityToForm() {
        CustomerForm form = customerService.toForm(testCustomer);

        assertThat(form.getId()).isEqualTo(testCustomer.getId());
        assertThat(form.getFirstName()).isEqualTo(testCustomer.getFirstName());
        assertThat(form.getLastName()).isEqualTo(testCustomer.getLastName());
        assertThat(form.getEmail()).isEqualTo(testCustomer.getEmail());
        assertThat(form.getStatus()).isEqualTo(testCustomer.getStatus());
        assertThat(form.getVersion()).isEqualTo(testCustomer.getVersion());
    }
}
