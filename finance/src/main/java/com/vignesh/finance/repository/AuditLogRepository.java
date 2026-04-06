package com.vignesh.finance.repository;

import com.vignesh.finance.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Get logs for specific user
    Page<AuditLog> findByUserId(Long userId, Pageable pageable);

    // Get logs for specific entity (e.g., all changes to FinanceRecord #5)
    List<AuditLog> findByEntityTypeAndEntityId(String entityType, Long entityId);

    // Get logs by action type
    Page<AuditLog> findByAction(String action, Pageable pageable);

    // Get logs within time range
    List<AuditLog> findByTimestampBetween(LocalDateTime start, LocalDateTime end);
}