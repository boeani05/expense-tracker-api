package com.boeani.expenseTrackerApi.repositories;

import com.boeani.expenseTrackerApi.entities.Expense;
import com.boeani.expenseTrackerApi.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByUserOrderByExpenseDateDesc(User user);

    List<Expense> findByUserAndExpenseDateGreaterThanEqualOrderByExpenseDateDesc(User user, LocalDate date);

    List<Expense> findByUserAndExpenseDateBetweenOrderByExpenseDateDesc(User user, LocalDate begin, LocalDate end);

    List<Expense> findByUserAndExpenseDateLessThanEqualOrderByExpenseDateDesc(User user, LocalDate end);

    Optional<Expense> findByIdAndUser(Long id, User user);
}
