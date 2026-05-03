package com.excellia.wallet.service;

import com.excellia.wallet.entity.AuditLog;
import com.excellia.wallet.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public void log(UUID userId, String action, String entity, String entityId, String details) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .userId(userId)
                    .action(action)
                    .entity(entity)
                    .entityId(entityId)
                    .details(details)
                    .status("SUCCESS")
                    .build();
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Erreur enregistrement audit log: {}", e.getMessage());
        }
    }

    public void logFailure(UUID userId, String action, String entity, String details) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .userId(userId)
                    .action(action)
                    .entity(entity)
                    .details(details)
                    .status("FAILURE")
                    .build();
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Erreur enregistrement audit log failure: {}", e.getMessage());
        }
    }

    public Page<AuditLog> getAllLogs(Pageable pageable) {
        return auditLogRepository.findAllByOrderByTimestampDesc(pageable);
    }
}
