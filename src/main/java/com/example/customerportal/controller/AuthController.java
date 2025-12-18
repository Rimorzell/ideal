package com.example.customerportal.controller;

import com.example.customerportal.dto.PasswordChangeForm;
import com.example.customerportal.service.UserService;
import com.example.customerportal.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller for authentication-related pages.
 */
@Controller
public class AuthController {

    private final UserService userService;
    private final SecurityUtils securityUtils;

    public AuthController(UserService userService, SecurityUtils securityUtils) {
        this.userService = userService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/profile")
    public String profilePage(Model model) {
        String username = SecurityUtils.getCurrentUsername();
        model.addAttribute("user", userService.findByUsername(username));
        return "profile";
    }

    @GetMapping("/profile/change-password")
    public String changePasswordForm(Model model) {
        model.addAttribute("passwordForm", new PasswordChangeForm());
        return "change-password";
    }

    @PostMapping("/profile/change-password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordChangeForm form,
                                  BindingResult result,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "change-password";
        }

        if (!form.isPasswordMatch()) {
            result.rejectValue("confirmPassword", "password.mismatch",
                "Passwords do not match");
            return "change-password";
        }

        try {
            String username = SecurityUtils.getCurrentUsername();
            userService.changePassword(
                username,
                form,
                securityUtils.getCurrentUserId(),
                username
            );
            redirectAttributes.addFlashAttribute("successMessage", "Password changed successfully");
            return "redirect:/profile";
        } catch (IllegalArgumentException e) {
            result.rejectValue("currentPassword", "password.incorrect", e.getMessage());
            return "change-password";
        }
    }
}
