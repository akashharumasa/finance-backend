package com.vignesh.finance.repository;

import com.vignesh.finance.entity.FinanceRecord;
import com.vignesh.finance.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinanceRecordRepository extends JpaRepository<FinanceRecord, Long> {

    // ── dashboard queries ─────────────────────────────────────────────────────

    // Sum by type (global — all users, all non-deleted records)
    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM FinanceRecord f WHERE f.type = :type")
    BigDecimal sumByType(@Param("type") TransactionType type);

    // Category-wise totals (native — bypasses JPQL limitation on GROUP BY aggregates)
    @Query(value = "SELECT category, SUM(amount) FROM finance_records WHERE is_deleted = false GROUP BY category",
            nativeQuery = true)
    List<Object[]> findCategoryWiseTotals();

    // Recent activity ordered by creation date
    Page<FinanceRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // Monthly trends (MySQL YEAR/MONTH functions — MySQL-specific, documented)
    @Query(value = "SELECT YEAR(transaction_date) as year, MONTH(transaction_date) as month, type, SUM(amount) as total " +
            "FROM finance_records WHERE is_deleted = false " +
            "GROUP BY YEAR(transaction_date), MONTH(transaction_date), type " +
            "ORDER BY year DESC, month DESC",
            nativeQuery = true)
    List<Object[]> findMonthlyTrends();

    // ── soft-delete queries ───────────────────────────────────────────────────

    // All soft-deleted records (native query bypasses @Where filter)
    @Query(value = "SELECT * FROM finance_records WHERE is_deleted = true", nativeQuery = true)
    List<FinanceRecord> findAllDeletedRecords();

    // Find a single soft-deleted record by ID (also bypasses @Where filter)
    // Used by restoreRecord() — findById() will never return deleted records
    @Query(value = "SELECT * FROM finance_records WHERE id = :id AND is_deleted = true", nativeQuery = true)
    Optional<FinanceRecord> findDeletedById(@Param("id") Long id);

    // ── FIX #3: Combined multi-filter search ──────────────────────────────────
    // The old implementation used an if/else-if chain in the service, so only the
    // FIRST non-null filter was applied and all others were silently ignored.
    // This JPQL query accepts all filter parameters at once.  Each condition is
    // short-circuited with `:param IS NULL OR ...` so passing null means "no filter
    // on this field", and any combination of non-null filters is applied together.
    @Query("SELECT f FROM FinanceRecord f WHERE " +
            "(:type IS NULL OR f.type = :type) AND " +
            "(:category IS NULL OR LOWER(f.category) = LOWER(:category)) AND " +
            "(:startDate IS NULL OR f.transactionDate >= :startDate) AND " +
            "(:endDate IS NULL OR f.transactionDate <= :endDate) AND " +
            "(:searchText IS NULL OR LOWER(f.description) LIKE LOWER(CONCAT('%', :searchText, '%')))")
    Page<FinanceRecord> findWithFilters(
            @Param("type") TransactionType type,
            @Param("category") String category,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("searchText") String searchText,
            Pageable pageable);
}
