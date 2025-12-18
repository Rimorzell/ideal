package com.example.customerportal.controller;

import com.example.customerportal.domain.Role;
import com.example.customerportal.domain.User;
import com.example.customerportal.dto.UserForm;
import com.example.customerportal.service.UserService;
import com.example.customerportal.util.SecurityUtils;
import jakarta.validation.Valid;
import java.security.SecureRandom;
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
 * Controller for admin user management pages.
 */
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private static final int PAGE_SIZE = 10;
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    private final UserService userService;
    private final SecurityUtils securityUtils;

    public AdminUserController(UserService userService, SecurityUtils securityUtils) {
        this.userService = userService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public String listUsers(@RequestParam(defaultValue = "0") int page, Model model) {
        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE, Sort.by("username"));
        Page<User> users = userService.findAll(pageRequest);

        model.addAttribute("users", users);
        model.addAttribute("currentPage", page);

        return "admin/users/list";
    }

    @GetMapping("/new")
    public String newUserForm(Model model) {
        model.addAttribute("userForm", new UserForm());
        model.addAttribute("roles", Role.values());
        model.addAttribute("isNew", true);

        return "admin/users/form";
    }

    @PostMapping
    public String createUser(@Valid @ModelAttribute("userForm") UserForm form,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {

        if (userService.isUsernameTaken(form.getUsername())) {
            result.rejectValue("username", "username.exists", "Username is already taken");
        }

        if (form.getPassword() == null || form.getPassword().isBlank()) {
            result.rejectValue("password", "password.required", "Password is required");
        } else if (!form.isPasswordMatch()) {
            result.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }

        if (result.hasErrors()) {
            model.addAttribute("roles", Role.values());
            model.addAttribute("isNew", true);
            return "admin/users/form";
        }

        userService.create(
            form,
            securityUtils.getCurrentUserId(),
            SecurityUtils.getCurrentUsername()
        );

        redirectAttributes.addFlashAttribute("successMessage", "User created successfully");
        return "redirect:/admin/users";
    }

    @GetMapping("/{id}/edit")
    public String editUserForm(@PathVariable UUID id, Model model) {
        User user = userService.findById(id);
        UserForm form = userService.toForm(user);

        model.addAttribute("userForm", form);
        model.addAttribute("user", user);
        model.addAttribute("roles", Role.values());
        model.addAttribute("isNew", false);

        return "admin/users/form";
    }

    @PostMapping("/{id}")
    public String updateUser(@PathVariable UUID id,
                              @Valid @ModelAttribute("userForm") UserForm form,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        form.setId(id);

        if (result.hasErrors()) {
            model.addAttribute("roles", Role.values());
            model.addAttribute("isNew", false);
            model.addAttribute("user", userService.findById(id));
            return "admin/users/form";
        }

        userService.update(
            id,
            form,
            securityUtils.getCurrentUserId(),
            SecurityUtils.getCurrentUsername()
        );

        redirectAttributes.addFlashAttribute("successMessage", "User updated successfully");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        String newPassword = generateRandomPassword(12);

        userService.resetPassword(
            id,
            newPassword,
            securityUtils.getCurrentUserId(),
            SecurityUtils.getCurrentUsername()
        );

        redirectAttributes.addFlashAttribute("successMessage",
            "Password reset successfully. New password: " + newPassword);
        return "redirect:/admin/users/" + id + "/edit";
    }

    @PostMapping("/{id}/unlock")
    public String unlockUser(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        userService.unlockUser(
            id,
            securityUtils.getCurrentUserId(),
            SecurityUtils.getCurrentUsername()
        );

        redirectAttributes.addFlashAttribute("successMessage", "User account unlocked");
        return "redirect:/admin/users/" + id + "/edit";
    }

    private String generateRandomPassword(int length) {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
