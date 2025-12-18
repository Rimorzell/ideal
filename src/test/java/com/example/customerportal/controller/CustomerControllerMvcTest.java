package com.example.customerportal.controller;

import com.example.customerportal.domain.Customer;
import com.example.customerportal.domain.CustomerStatus;
import com.example.customerportal.dto.CustomerForm;
import com.example.customerportal.service.CustomerService;
import com.example.customerportal.util.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerController.class)
@ActiveProfiles("test")
class CustomerControllerMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CustomerService customerService;

    @MockBean
    private SecurityUtils securityUtils;

    private Customer testCustomer;
    private UUID testId;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        testCustomer = new Customer();
        testCustomer.setId(testId);
        testCustomer.setFirstName("John");
        testCustomer.setLastName("Doe");
        testCustomer.setEmail("john@example.com");
        testCustomer.setStatus(CustomerStatus.ACTIVE);
        testCustomer.setVersion(0L);
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void listCustomers_asViewer_returnsCustomerList() throws Exception {
        when(customerService.findAll(any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(testCustomer)));

        mockMvc.perform(get("/customers"))
            .andExpect(status().isOk())
            .andExpect(view().name("customers/list"))
            .andExpect(model().attributeExists("customers"));
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void newCustomerForm_asViewer_redirects() throws Exception {
        mockMvc.perform(get("/customers/new"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customers"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void newCustomerForm_asStaff_showsForm() throws Exception {
        mockMvc.perform(get("/customers/new"))
            .andExpect(status().isOk())
            .andExpect(view().name("customers/form"))
            .andExpect(model().attributeExists("customerForm"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void newCustomerForm_asAdmin_showsForm() throws Exception {
        mockMvc.perform(get("/customers/new"))
            .andExpect(status().isOk())
            .andExpect(view().name("customers/form"))
            .andExpect(model().attributeExists("customerForm"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void createCustomer_validForm_redirectsToCustomer() throws Exception {
        when(customerService.isEmailTaken(any(), any())).thenReturn(false);
        when(customerService.create(any(CustomerForm.class), any(), any()))
            .thenReturn(testCustomer);

        mockMvc.perform(post("/customers")
                .with(csrf())
                .param("firstName", "John")
                .param("lastName", "Doe")
                .param("email", "john@example.com")
                .param("status", "ACTIVE"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customers/" + testId));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void createCustomer_invalidForm_showsErrors() throws Exception {
        mockMvc.perform(post("/customers")
                .with(csrf())
                .param("firstName", "")
                .param("lastName", "")
                .param("email", "invalid-email"))
            .andExpect(status().isOk())
            .andExpect(view().name("customers/form"))
            .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void createCustomer_asViewer_redirects() throws Exception {
        mockMvc.perform(post("/customers")
                .with(csrf())
                .param("firstName", "John")
                .param("lastName", "Doe")
                .param("email", "john@example.com"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customers"));
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewCustomer_asViewer_showsDetails() throws Exception {
        when(customerService.findById(testId)).thenReturn(testCustomer);

        mockMvc.perform(get("/customers/" + testId))
            .andExpect(status().isOk())
            .andExpect(view().name("customers/view"))
            .andExpect(model().attributeExists("customer"));
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void editCustomerForm_asViewer_redirects() throws Exception {
        mockMvc.perform(get("/customers/" + testId + "/edit"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customers/" + testId));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void editCustomerForm_asStaff_showsForm() throws Exception {
        CustomerForm form = new CustomerForm();
        form.setId(testId);
        when(customerService.findById(testId)).thenReturn(testCustomer);
        when(customerService.toForm(testCustomer)).thenReturn(form);

        mockMvc.perform(get("/customers/" + testId + "/edit"))
            .andExpect(status().isOk())
            .andExpect(view().name("customers/form"))
            .andExpect(model().attributeExists("customerForm"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void updateCustomer_validForm_redirectsToCustomer() throws Exception {
        when(customerService.isEmailTaken(any(), eq(testId))).thenReturn(false);
        when(customerService.update(eq(testId), any(CustomerForm.class), any(), any()))
            .thenReturn(testCustomer);

        mockMvc.perform(post("/customers/" + testId)
                .with(csrf())
                .param("firstName", "Jane")
                .param("lastName", "Doe")
                .param("email", "jane@example.com")
                .param("status", "ACTIVE"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customers/" + testId));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void archiveCustomer_asStaff_archivesAndRedirects() throws Exception {
        mockMvc.perform(post("/customers/" + testId + "/archive")
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customers"));

        verify(customerService).archive(eq(testId), any(), any());
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void archiveCustomer_asViewer_redirectsWithoutArchiving() throws Exception {
        mockMvc.perform(post("/customers/" + testId + "/archive")
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customers/" + testId));
    }

    @Test
    void listCustomers_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/customers"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));
    }
}
