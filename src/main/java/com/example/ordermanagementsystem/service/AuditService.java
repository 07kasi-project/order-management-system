package com.example.ordermanagementsystem.service;

import com.example.ordermanagementsystem.entity.AuditLog;
import com.example.ordermanagementsystem.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Log audit event in SEPARATE transaction
     *
     * CRITICAL: Uses REQUIRES_NEW propagation
     * - Creates independent transaction (TX2)
     * - Suspends calling transaction (TX1)
     * - Commits TX2 regardless of TX1 outcome
     *
     * Use case: Log must persist even if main operation fails
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logOrderAttempt(String customerId, String action, String status,
                                Long orderId, String details, String errorMessage) {

        log.info("Audit: {} - {} - {}", action, status, customerId);

        AuditLog auditLog = new AuditLog();
        auditLog.setAction(action);
        auditLog.setUserId(customerId);
        auditLog.setEntityType("ORDER");
        auditLog.setEntityId(orderId);
        auditLog.setStatus(status);
        auditLog.setDetails(details);
        auditLog.setErrorMessage(errorMessage);

        try {
            auditLogRepository.save(auditLog);
            log.info("Audit log saved: {}", auditLog.getId());

        } catch (Exception e) {
            // CRITICAL: Don't throw exception
            // Audit failure shouldn't break main transaction
            log.error("Failed to save audit log: {}", e.getMessage());
        }
    }

    /**
     * Log successful order creation
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logOrderCreated(String customerId, Long orderId, String orderNumber) {
        logOrderAttempt(
                customerId,
                "ORDER_CREATED",
                "SUCCESS",
                orderId,
                "Order: " + orderNumber,
                null
        );
    }

    /**
     * Log failed order attempt
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logOrderFailed(String customerId, String reason) {
        logOrderAttempt(
                customerId,
                "ORDER_CREATION_FAILED",
                "FAILURE",
                null,
                null,
                reason
        );
    }

    /**
     * Log order cancellation
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logOrderCancelled(String customerId, Long orderId, String reason) {
        logOrderAttempt(
                customerId,
                "ORDER_CANCELLED",
                "SUCCESS",
                orderId,
                reason,
                null
        );
    }
}