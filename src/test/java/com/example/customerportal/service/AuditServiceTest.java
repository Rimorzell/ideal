package com.example.customerportal.service;

import com.example.customerportal.domain.AuditLog;
import com.example.customerportal.repository.AuditLogRepository;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditService auditService;

    @Test
    void logAction_createsCorrectAuditLog() {
        UUID actorId = UUID.randomUUID();
        UUID entityId = UUID.randomUUID();

        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        auditService.logAction(actorId, "admin", "CUSTOMER_CREATED",
            "Customer", entityId, "Test details");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertThat(saved.getActorUserId()).isEqualTo(actorId);
        assertThat(saved.getActorUsername()).isEqualTo("admin");
        assertThat(saved.getAction()).isEqualTo("CUSTOMER_CREATED");
        assertThat(saved.getEntityType()).isEqualTo("Customer");
        assertThat(saved.getEntityId()).isEqualTo(entityId);
        assertThat(saved.getDetails()).isEqualTo("Test details");
    }

    @Test
    void getAllLogs_returnsPageOfLogs() {
        PageRequest pageable = PageRequest.of(0, 10);
        AuditLog log = new AuditLog();
        Page<AuditLog> expectedPage = new PageImpl<>(List.of(log));

        when(auditLogRepository.findAllByOrderByCreatedAtDesc(pageable)).thenReturn(expectedPage);

        Page<AuditLog> result = auditService.getAllLogs(pageable);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getLogsByEntityType_returnsFilteredLogs() {
        PageRequest pageable = PageRequest.of(0, 10);
        AuditLog log = new AuditLog();
        Page<AuditLog> expectedPage = new PageImpl<>(List.of(log));

        when(auditLogRepository.findByEntityTypeOrderByCreatedAtDesc("Customer", pageable))
            .thenReturn(expectedPage);

        Page<AuditLog> result = auditService.getLogsByEntityType("Customer", pageable);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getLogsByEntity_returnsEntitySpecificLogs() {
        UUID entityId = UUID.randomUUID();
        PageRequest pageable = PageRequest.of(0, 10);
        AuditLog log = new AuditLog();
        Page<AuditLog> expectedPage = new PageImpl<>(List.of(log));

        when(auditLogRepository.findByEntityTypeAndEntityId("Customer", entityId, pageable))
            .thenReturn(expectedPage);

        Page<AuditLog> result = auditService.getLogsByEntity("Customer", entityId, pageable);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void searchLogs_withFilters_returnsFilteredLogs() {
        PageRequest pageable = PageRequest.of(0, 10);
        AuditLog log = new AuditLog();
        Page<AuditLog> expectedPage = new PageImpl<>(List.of(log));

        when(auditLogRepository.searchLogs("Customer", "CUSTOMER_CREATED", pageable))
            .thenReturn(expectedPage);

        Page<AuditLog> result = auditService.searchLogs("Customer", "CUSTOMER_CREATED", pageable);

        assertThat(result.getContent()).hasSize(1);
    }
}
