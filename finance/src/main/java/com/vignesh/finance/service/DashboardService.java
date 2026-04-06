package com.vignesh.finance.service;

import com.vignesh.finance.dto.response.DashboardSummaryResponse;
import com.vignesh.finance.enums.TransactionType;
import com.vignesh.finance.repository.FinanceRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private FinanceRecordRepository financeRecordRepository;

    public DashboardSummaryResponse getSummary() {
        BigDecimal totalIncome = financeRecordRepository.sumByType(TransactionType.INCOME);
        BigDecimal totalExpense = financeRecordRepository.sumByType(TransactionType.EXPENSE);

        if (totalIncome == null) totalIncome = BigDecimal.ZERO;
        if (totalExpense == null) totalExpense = BigDecimal.ZERO;

        BigDecimal netBalance = totalIncome.subtract(totalExpense);
        Map<String, BigDecimal> categoryTotals = getCategoryWiseTotals();
        long totalRecords = financeRecordRepository.count();

        return new DashboardSummaryResponse(totalIncome, totalExpense, netBalance, categoryTotals, totalRecords);
    }

    public Map<String, BigDecimal> getCategoryWiseTotals() {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        List<Object[]> rows = financeRecordRepository.findCategoryWiseTotals();
        for (Object[] row : rows) {
            String category = (String) row[0];
            BigDecimal total = row[1] != null ? new BigDecimal(row[1].toString()) : BigDecimal.ZERO;
            totals.put(category, total);
        }
        return totals;
    }

    public List<Map<String, Object>> getMonthlyTrends() {
        List<Object[]> rows = financeRecordRepository.findMonthlyTrends();
        return rows.stream().map(row -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("year", row[0]);
            entry.put("month", row[1]);
            entry.put("type", row[2]);
            entry.put("total", row[3] != null ? new BigDecimal(row[3].toString()) : BigDecimal.ZERO);
            return entry;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getRecentActivity(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return financeRecordRepository.findAllByOrderByCreatedAtDesc(pageable)
                .stream()
                .map(record -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("id", record.getId());
                    entry.put("amount", record.getAmount());
                    entry.put("type", record.getType().name());
                    entry.put("category", record.getCategory());
                    entry.put("date", record.getTransactionDate().toString());
                    entry.put("description", record.getDescription() != null ? record.getDescription() : "");
                    entry.put("createdBy", record.getUser().getUsername());
                    return entry;
                })
                .collect(Collectors.toList());
    }
    // FIX #6: Removed unused private getCurrentUser() method that was left over
    // from a refactor.  DashboardService uses global aggregates, not per-user data.
}
