package com.example.customerportal.controller;

import com.example.customerportal.domain.AuditLog;
import com.example.customerportal.service.AuditService;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controller for audit log viewing.
 */
@Controller
@RequestMapping("/admin/audit")
public class AuditController {

    private static final int PAGE_SIZE = 20;

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public String listAuditLogs(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE);
        Page<AuditLog> logs;

        if (entityId != null && entityType != null) {
            logs = auditService.getLogsByEntity(entityType, entityId, pageRequest);
        } else if (entityType != null || action != null) {
            logs = auditService.searchLogs(entityType, action, pageRequest);
        } else {
            logs = auditService.getAllLogs(pageRequest);
        }

        model.addAttribute("logs", logs);
        model.addAttribute("entityType", entityType);
        model.addAttribute("action", action);
        model.addAttribute("entityId", entityId);
        model.addAttribute("currentPage", page);

        return "admin/audit/list";
    }
}
