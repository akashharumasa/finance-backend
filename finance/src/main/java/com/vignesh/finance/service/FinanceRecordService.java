package com.vignesh.finance.service;

import com.vignesh.finance.dto.request.FinanceRecordRequest;
import com.vignesh.finance.dto.response.FinanceRecordResponse;
import com.vignesh.finance.dto.response.PaginatedResponse;
import com.vignesh.finance.entity.FinanceRecord;
import com.vignesh.finance.entity.User;
import com.vignesh.finance.enums.RoleType;
import com.vignesh.finance.enums.TransactionType;
import com.vignesh.finance.exception.AccessDeniedException;
import com.vignesh.finance.exception.BadRequestException;
import com.vignesh.finance.exception.ResourceNotFoundException;
import com.vignesh.finance.repository.FinanceRecordRepository;
import com.vignesh.finance.repository.UserRepository;
import com.vignesh.finance.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FinanceRecordService {

    @Autowired
    private FinanceRecordRepository financeRecordRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogService auditLogService;

    // ADMIN ONLY: Create record
    @Transactional
    public FinanceRecordResponse createRecord(FinanceRecordRequest request) {
        User currentUser = getCurrentUser();

        // Guard: @PreAuthorize on the controller already enforces ADMIN role.
        // This service-level check provides a defence-in-depth safety net.
        if (!isAdmin(currentUser)) {
            throw new AccessDeniedException("Only admins can create finance records");
        }

        FinanceRecord record = new FinanceRecord();
        record.setUser(currentUser);
        record.setAmount(request.getAmount());
        record.setType(request.getType());
        record.setCategory(request.getCategory());
        record.setTransactionDate(request.getTransactionDate());
        record.setDescription(request.getDescription());

        FinanceRecord saved = financeRecordRepository.save(record);

        // FIX #2 (related): toString() no longer triggers a lazy-load of user
        auditLogService.logAction("CREATE", "FinanceRecord", saved.getId(), null, saved.toString());

        return convertToResponse(saved);
    }

    // ANALYST & ADMIN: View all records (paginated)
    public PaginatedResponse<FinanceRecordResponse> getAllRecords(Pageable pageable) {
        // @PreAuthorize on the controller already enforces the role; the redundant
        // service-level check has been removed to keep the code clean.
        Page<FinanceRecord> records = financeRecordRepository.findAll(pageable);
        return convertToPaginatedResponse(records);
    }

    // ANALYST & ADMIN: View specific record
    public FinanceRecordResponse getRecordById(Long id) {
        FinanceRecord record = financeRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinanceRecord", "id", id));
        return convertToResponse(record);
    }

    // ADMIN ONLY: Update record
    @Transactional
    public FinanceRecordResponse updateRecord(Long id, FinanceRecordRequest request) {
        User currentUser = getCurrentUser();

        if (!isAdmin(currentUser)) {
            throw new AccessDeniedException("Only admins can update finance records");
        }

        FinanceRecord record = financeRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinanceRecord", "id", id));

        String oldValue = record.toString();

        record.setAmount(request.getAmount());
        record.setType(request.getType());
        record.setCategory(request.getCategory());
        record.setTransactionDate(request.getTransactionDate());
        record.setDescription(request.getDescription());

        FinanceRecord updated = financeRecordRepository.save(record);

        auditLogService.logAction("UPDATE", "FinanceRecord", id, oldValue, updated.toString());

        return convertToResponse(updated);
    }

    // ADMIN ONLY: Delete record (soft delete)
    @Transactional
    public void deleteRecord(Long id) {
        User currentUser = getCurrentUser();

        if (!isAdmin(currentUser)) {
            throw new AccessDeniedException("Only admins can delete finance records");
        }

        FinanceRecord record = financeRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinanceRecord", "id", id));

        auditLogService.logAction("DELETE", "FinanceRecord", id, record.toString(), null);

        // Explicit soft delete — safe regardless of Hibernate flush behaviour
        record.setDeleted(true);
        record.setDeletedAt(LocalDateTime.now());
        financeRecordRepository.save(record);
    }

    // ANALYST & ADMIN: Search with combined filters
    // FIX #3: The old implementation used an if/else-if chain, meaning only the
    // FIRST matching filter was applied and all others were silently ignored.
    // For example, passing type=INCOME&startDate=2024-01-01 would only filter by
    // type — the date range was dropped.  The new implementation uses JPQL
    // specification-style filtering via a dedicated repository method that accepts
    // all parameters at once, so any combination of filters works correctly.
    public PaginatedResponse<FinanceRecordResponse> searchRecords(
            TransactionType type,
            String category,
            LocalDate startDate,
            LocalDate endDate,
            String searchText,
            Pageable pageable) {

        // Validate date range when both bounds are provided
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("endDate must not be before startDate");
        }

        Page<FinanceRecord> records = financeRecordRepository
                .findWithFilters(type, category, startDate, endDate, searchText, pageable);

        return convertToPaginatedResponse(records);
    }

    // ADMIN ONLY: View deleted records
    public List<FinanceRecordResponse> getDeletedRecords() {
        User currentUser = getCurrentUser();

        if (!isAdmin(currentUser)) {
            throw new AccessDeniedException("Only admins can view deleted records");
        }

        return financeRecordRepository.findAllDeletedRecords().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // ADMIN ONLY: Restore soft-deleted record
    @Transactional
    public FinanceRecordResponse restoreRecord(Long id) {
        User currentUser = getCurrentUser();

        if (!isAdmin(currentUser)) {
            throw new AccessDeniedException("Only admins can restore records");
        }

        // findById() is blocked by @Where(clause = "is_deleted = false").
        // findDeletedById() uses a native query that bypasses that filter.
        FinanceRecord record = financeRecordRepository.findDeletedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinanceRecord", "id", id));

        record.setDeleted(false);
        record.setDeletedAt(null);

        FinanceRecord restored = financeRecordRepository.save(record);

        auditLogService.logAction("RESTORE", "FinanceRecord", id, null, restored.toString());

        return convertToResponse(restored);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        return userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userDetails.getId()));
    }

    private boolean isAdmin(User user) {
        return user.getRoles().stream()
                .anyMatch(role -> role.getName().equals(RoleType.ADMIN));
    }

    private FinanceRecordResponse convertToResponse(FinanceRecord record) {
        FinanceRecordResponse response = new FinanceRecordResponse();
        response.setId(record.getId());
        response.setAmount(record.getAmount());
        response.setType(record.getType());
        response.setCategory(record.getCategory());
        response.setTransactionDate(record.getTransactionDate());
        response.setDescription(record.getDescription());
        response.setCreatedBy(record.getUser().getUsername());
        response.setCreatedAt(record.getCreatedAt());
        return response;
    }

    private PaginatedResponse<FinanceRecordResponse> convertToPaginatedResponse(Page<FinanceRecord> page) {
        List<FinanceRecordResponse> content = page.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());

        return new PaginatedResponse<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
