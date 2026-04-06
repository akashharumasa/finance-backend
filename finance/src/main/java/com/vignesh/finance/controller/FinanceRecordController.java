package com.vignesh.finance.controller;

import com.vignesh.finance.dto.request.FinanceRecordRequest;
import com.vignesh.finance.dto.response.FinanceRecordResponse;
import com.vignesh.finance.dto.response.MessageResponse;
import com.vignesh.finance.dto.response.PaginatedResponse;
import com.vignesh.finance.enums.TransactionType;
import com.vignesh.finance.service.FinanceRecordService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/finance")
@CrossOrigin(origins = "*", maxAge = 3600)
public class FinanceRecordController {

    @Autowired
    private FinanceRecordService financeRecordService;

    // ADMIN ONLY: Create new record
    // FIX #7: Changed from 200 OK to 201 Created — POST that creates a resource
    // should return 201 per HTTP semantics.
    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FinanceRecordResponse> createRecord(
            @Valid @RequestBody FinanceRecordRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(financeRecordService.createRecord(request));
    }

    // ANALYST & ADMIN: Get all records (paginated)
    @GetMapping
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    public ResponseEntity<PaginatedResponse<FinanceRecordResponse>> getAllRecords(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(financeRecordService.getAllRecords(pageable));
    }

    // ANALYST & ADMIN: Get specific record
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    public ResponseEntity<FinanceRecordResponse> getRecordById(@PathVariable Long id) {
        return ResponseEntity.ok(financeRecordService.getRecordById(id));
    }

    // ADMIN ONLY: Update record
    @PutMapping("/update/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FinanceRecordResponse> updateRecord(
            @PathVariable Long id,
            @Valid @RequestBody FinanceRecordRequest request) {

        return ResponseEntity.ok(financeRecordService.updateRecord(id, request));
    }

    // ADMIN ONLY: Delete record (soft delete)
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> deleteRecord(@PathVariable Long id) {
        financeRecordService.deleteRecord(id);
        return ResponseEntity.ok(new MessageResponse("Record deleted successfully"));
    }

    // ANALYST & ADMIN: Search and filter records (all filters combinable)
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    public ResponseEntity<PaginatedResponse<FinanceRecordResponse>> searchRecords(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String searchText,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(financeRecordService.searchRecords(
                type, category, startDate, endDate, searchText, pageable));
    }

    // ADMIN ONLY: View deleted records
    @GetMapping("/deleted")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<FinanceRecordResponse>> getDeletedRecords() {
        return ResponseEntity.ok(financeRecordService.getDeletedRecords());
    }

    // ADMIN ONLY: Restore deleted record
    @PostMapping("/restore/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FinanceRecordResponse> restoreRecord(@PathVariable Long id) {
        return ResponseEntity.ok(financeRecordService.restoreRecord(id));
    }
}
