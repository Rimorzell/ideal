package com.example.customerportal.controller;

import com.example.customerportal.domain.Customer;
import com.example.customerportal.domain.CustomerStatus;
import com.example.customerportal.dto.AddressForm;
import com.example.customerportal.dto.CustomerForm;
import com.example.customerportal.service.CustomerService;
import com.example.customerportal.util.SecurityUtils;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller for customer management pages.
 */
@Controller
@RequestMapping("/customers")
public class CustomerController {

    private static final int PAGE_SIZE = 10;

    private final CustomerService customerService;
    private final SecurityUtils securityUtils;

    public CustomerController(CustomerService customerService, SecurityUtils securityUtils) {
        this.customerService = customerService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public String listCustomers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "lastName") String sort,
            @RequestParam(defaultValue = "asc") String dir,
            Model model) {

        Sort.Direction direction = "desc".equalsIgnoreCase(dir)
            ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE, Sort.by(direction, sort));

        Page<Customer> customers = customerService.findAll(q, status, pageRequest);

        model.addAttribute("customers", customers);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", page);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("statuses", CustomerStatus.values());
        model.addAttribute("canWrite", SecurityUtils.canWrite());

        return "customers/list";
    }

    @GetMapping("/new")
    public String newCustomerForm(Model model) {
        if (!SecurityUtils.canWrite()) {
            return "redirect:/customers";
        }

        CustomerForm form = new CustomerForm();
        form.getAddresses().add(new AddressForm()); // Add one empty address by default
        model.addAttribute("customerForm", form);
        model.addAttribute("statuses", CustomerStatus.values());
        model.addAttribute("isNew", true);

        return "customers/form";
    }

    @PostMapping
    public String createCustomer(@Valid @ModelAttribute("customerForm") CustomerForm form,
                                  BindingResult result,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (!SecurityUtils.canWrite()) {
            return "redirect:/customers";
        }

        if (customerService.isEmailTaken(form.getEmail(), null)) {
            result.rejectValue("email", "email.exists", "Email is already in use");
        }

        if (result.hasErrors()) {
            model.addAttribute("statuses", CustomerStatus.values());
            model.addAttribute("isNew", true);
            return "customers/form";
        }

        Customer customer = customerService.create(
            form,
            securityUtils.getCurrentUserId(),
            SecurityUtils.getCurrentUsername()
        );

        redirectAttributes.addFlashAttribute("successMessage",
            "Customer created successfully");
        return "redirect:/customers/" + customer.getId();
    }

    @GetMapping("/{id}")
    public String viewCustomer(@PathVariable UUID id, Model model) {
        Customer customer = customerService.findById(id);
        model.addAttribute("customer", customer);
        model.addAttribute("canWrite", SecurityUtils.canWrite());
        return "customers/view";
    }

    @GetMapping("/{id}/edit")
    public String editCustomerForm(@PathVariable UUID id, Model model) {
        if (!SecurityUtils.canWrite()) {
            return "redirect:/customers/" + id;
        }

        Customer customer = customerService.findById(id);
        CustomerForm form = customerService.toForm(customer);

        if (form.getAddresses().isEmpty()) {
            form.getAddresses().add(new AddressForm());
        }

        model.addAttribute("customerForm", form);
        model.addAttribute("statuses", CustomerStatus.values());
        model.addAttribute("isNew", false);

        return "customers/form";
    }

    @PostMapping("/{id}")
    public String updateCustomer(@PathVariable UUID id,
                                  @Valid @ModelAttribute("customerForm") CustomerForm form,
                                  BindingResult result,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (!SecurityUtils.canWrite()) {
            return "redirect:/customers/" + id;
        }

        form.setId(id);

        if (customerService.isEmailTaken(form.getEmail(), id)) {
            result.rejectValue("email", "email.exists", "Email is already in use");
        }

        if (result.hasErrors()) {
            model.addAttribute("statuses", CustomerStatus.values());
            model.addAttribute("isNew", false);
            return "customers/form";
        }

        try {
            customerService.update(
                id,
                form,
                securityUtils.getCurrentUserId(),
                SecurityUtils.getCurrentUsername()
            );
            redirectAttributes.addFlashAttribute("successMessage",
                "Customer updated successfully");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/customers/" + id;
    }

    @PostMapping("/{id}/archive")
    public String archiveCustomer(@PathVariable UUID id,
                                   RedirectAttributes redirectAttributes) {
        if (!SecurityUtils.canWrite()) {
            return "redirect:/customers/" + id;
        }

        customerService.archive(
            id,
            securityUtils.getCurrentUserId(),
            SecurityUtils.getCurrentUsername()
        );

        redirectAttributes.addFlashAttribute("successMessage",
            "Customer archived successfully");
        return "redirect:/customers";
    }
}
