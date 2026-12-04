package com.sthreeconnect.repository;

import com.sthreeconnect.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByGroupIdOrderByExpenseDateDescCreatedAtDesc(Long groupId);
    List<Expense> findByGroupIdAndExpenseDateBetweenOrderByExpenseDateDesc(Long groupId, LocalDate start, LocalDate end);
}
