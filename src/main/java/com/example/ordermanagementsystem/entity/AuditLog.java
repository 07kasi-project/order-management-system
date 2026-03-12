package com.example.ordermanagementsystem.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "AUDIT_LOGS", indexes = {
        @Index(name = "idx_audit_action", columnList = "action"),
        @Index(name = "idx_audit_timestamp", columnList = "timestamp"),
        @Index(name = "idx_audit_user", columnList = "userId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "audit_seq")
    @SequenceGenerator(name = "audit_seq", sequenceName = "AUDIT_LOG_SEQ", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 50)
    private String action;  // e.g., "ORDER_CREATED", "ORDER_FAILED", "ORDER_CANCELLED"

    @Column(nullable = false, length = 100)
    private String userId;  // customerId or system user

    @Column(length = 50)
    private String entityType;  // e.g., "ORDER"

    private Long entityId;  // Order ID (if created)

    @Column(length = 500)
    private String details;  // JSON or description

    @Column(length = 20)
    private String status;  // "SUCCESS", "FAILURE"

    @Column(length = 1000)
    private String errorMessage;  // If failed

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        timestamp = LocalDateTime.now();
    }
}