package com.vignesh.finance.service;

import com.vignesh.finance.entity.AuditLog;
import com.vignesh.finance.entity.User;
import com.vignesh.finance.repository.AuditLogRepository;
import com.vignesh.finance.repository.UserRepository;
import com.vignesh.finance.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public void logAction(String action, String entityType, Long entityId, String oldValue, String newValue) {
        AuditLog log = new AuditLog();

        // Get current user if available
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof UserDetailsImpl) {
                UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
                User user = userRepository.findById(userDetails.getId()).orElse(null);
                log.setUser(user);
            }
        } catch (Exception e) {
            // If no user logged in (system action), leave user as null
        }

        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setOldValue(oldValue);
        log.setNewValue(newValue);

        auditLogRepository.save(log);
    }
}