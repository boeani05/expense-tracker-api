package com.boeani.expenseTrackerApi.services;

import com.boeani.expenseTrackerApi.dtos.CreateExpenseRequest;
import com.boeani.expenseTrackerApi.dtos.ExpenseResponse;
import com.boeani.expenseTrackerApi.entities.Expense;
import com.boeani.expenseTrackerApi.entities.User;
import com.boeani.expenseTrackerApi.exceptions.ExpenseDateInFutureException;
import com.boeani.expenseTrackerApi.repositories.ExpenseRepository;
import com.boeani.expenseTrackerApi.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExpenseService {

    private static final String EXPENSE_DATE_IN_FUTURE = "The entered expense date is in the future. Select a valid date!";

    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;
    private final Clock clock;

    public ExpenseService(UserRepository userRepository, ExpenseRepository expenseRepository, Clock clock) {
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
        this.clock = clock;
    }

    public ExpenseResponse createExpense(CreateExpenseRequest expenseRequest, String email) {
        if (expenseRequest.expenseDate().isAfter(LocalDate.now(clock))) {
            throw new ExpenseDateInFutureException(EXPENSE_DATE_IN_FUTURE);
        }

        User user = userRepository.findByEmail(email).orElseThrow();

        Expense expense = new Expense(expenseRequest.amount(), expenseRequest.category(), expenseRequest.description(), expenseRequest.expenseDate(), user);

        Expense savedExpense = expenseRepository.save(expense);

        return new ExpenseResponse(savedExpense.getId(), savedExpense.getAmount(), savedExpense.getCategory(), savedExpense.getDescription(), savedExpense.getExpenseDate());
    }

    public List<ExpenseResponse> listExpenses() {
        List<Expense> expenses = expenseRepository.findAll();

        List<ExpenseResponse> expenseResponses = new ArrayList<>();

        for (Expense expense : expenses) {
            expenseResponses.add(new ExpenseResponse(expense.getId(), expense.getAmount(), expense.getCategory(), expense.getDescription(), expense.getExpenseDate()));
        }

        return expenseResponses;
    }
}
