package com.vignesh.finance.dto.response;

import com.vignesh.finance.enums.TransactionType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class FinanceRecordResponse {

    private Long id;
    private BigDecimal amount;
    private TransactionType type;
    private String category;
    private LocalDate transactionDate;
    private String description;
    private String createdBy;  // username of the user who created it
    private LocalDateTime createdAt;
}