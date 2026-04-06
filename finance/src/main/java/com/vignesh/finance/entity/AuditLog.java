package com.vignesh.finance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    private String action;        // CREATE, UPDATE, DELETE, LOGIN, etc.
    private String entityType;    // FinanceRecord, User, etc.
    private Long entityId;        // ID of the affected record

    @Column(columnDefinition = "TEXT")
    private String oldValue;      // JSON of old data

    @Column(columnDefinition = "TEXT")
    private String newValue;      // JSON of new data

    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        timestamp = LocalDateTime.now();
    }
}