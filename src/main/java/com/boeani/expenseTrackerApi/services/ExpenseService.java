package com.boeani.expenseTrackerApi.services;

import com.boeani.expenseTrackerApi.dtos.CreateExpenseRequest;
import com.boeani.expenseTrackerApi.dtos.ExpenseResponse;
import com.boeani.expenseTrackerApi.dtos.PatchExpenseRequest;
import com.boeani.expenseTrackerApi.dtos.TimeFilter;
import com.boeani.expenseTrackerApi.entities.Expense;
import com.boeani.expenseTrackerApi.entities.User;
import com.boeani.expenseTrackerApi.exceptions.ExpenseDateInFutureException;
import com.boeani.expenseTrackerApi.exceptions.ExpenseNotFoundException;
import com.boeani.expenseTrackerApi.exceptions.TimeNotInOrderException;
import com.boeani.expenseTrackerApi.repositories.ExpenseRepository;
import com.boeani.expenseTrackerApi.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class ExpenseService {

    private static final String EXPENSE_DATE_IN_FUTURE = "The entered expense date is in the future. Select a valid date!";
    private static final String EXPENSE_NOT_FOUND = "Expense not found";
    private static final String TIME_NOT_IN_ORDER = "End date is before begin date!";

    private static final int LAST_WEEK_DURATION_IN_DAYS = 7;
    private static final int LAST_MONTH_DURATION_IN_DAYS = 30;
    private static final int LAST_THREE_MONTHS_IN_DAYS = 90;

    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;
    private final Clock clock;

    public ExpenseService(UserRepository userRepository, ExpenseRepository expenseRepository, Clock clock) {
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
        this.clock = clock;
    }

    public ExpenseResponse createExpense(CreateExpenseRequest expenseRequest, String email) {
        rejectFutureDate(expenseRequest.expenseDate());

        User user = fetchUser(email);

        Expense expense = new Expense(expenseRequest.amount(), expenseRequest.category(), expenseRequest.description(), expenseRequest.expenseDate(), user);

        Expense savedExpense = expenseRepository.save(expense);

        return toExpenseResponse(savedExpense);
    }

    public List<ExpenseResponse> listExpenses(String email, TimeFilter timeFilter, LocalDate begin, LocalDate end) {
        User user = fetchUser(email);

        if (timeFilter == null) {
            return fetchAllExpenses(user);
        } else {
            switch (timeFilter) {
                case LAST_WEEK -> {
                    return fetchExpensesWithTimeFilterNoEnd(user, LocalDate.now(clock).minusDays(LAST_WEEK_DURATION_IN_DAYS));
                }
                case LAST_MONTH -> {
                    return fetchExpensesWithTimeFilterNoEnd(user, LocalDate.now(clock).minusDays(LAST_MONTH_DURATION_IN_DAYS));
                }
                case LAST_THREE_MONTHS -> {
                    return fetchExpensesWithTimeFilterNoEnd(user, LocalDate.now(clock).minusDays(LAST_THREE_MONTHS_IN_DAYS));
                }
                case CUSTOM -> {
                    return fetchExpensesWithTimeFilter(user, begin, end);
                }
                default -> {
                    return null;
                }
            }
        }
    }

    public void deleteExpense(Long id, String email) {
        Expense expense = fetchOwnedExpense(id, email);

        expenseRepository.delete(expense);
    }

    public ExpenseResponse editExpense(PatchExpenseRequest expenseRequest, Long id, String email) {
        Expense expense = fetchOwnedExpense(id, email);

        if (expenseRequest.amount() != null) {
            expense.changeAmount(expenseRequest.amount());
        }

        if (expenseRequest.category() != null) {
            expense.changeCategory(expenseRequest.category());
        }

        if (expenseRequest.description() != null) {
            expense.changeDescription(expenseRequest.description());
        }

        if (expenseRequest.expenseDate() != null) {
            rejectFutureDate(expenseRequest.expenseDate());

            expense.changeExpenseDate(expenseRequest.expenseDate());
        }

        expenseRepository.save(expense);

        return toExpenseResponse(expense);
    }

    private ExpenseResponse toExpenseResponse(Expense expense) {
        return new ExpenseResponse(expense.getId(), expense.getAmount(), expense.getCategory(), expense.getDescription(), expense.getExpenseDate());
    }

    private User fetchUser(String email) {
        return userRepository.findByEmail(email).orElseThrow();
    }

    private Expense fetchOwnedExpense(Long id, String email) {
        return expenseRepository.findByIdAndUser(id, fetchUser(email)).orElseThrow(() -> new ExpenseNotFoundException(EXPENSE_NOT_FOUND));
    }

    private List<ExpenseResponse> fetchExpensesWithTimeFilter(User user, LocalDate begin, LocalDate end) {
        if (begin == null && end == null) {
            return fetchAllExpenses(user);
        }

        if (begin == null) {
            return fetchExpensesWithTimeFilterNoBegin(user, end);
        }

        if (end == null) {
            return fetchExpensesWithTimeFilterNoEnd(user, begin);
        }

        rejectTimeNotInOrder(begin, end);

        return expenseRepository.findByUserAndExpenseDateBetweenOrderByExpenseDateDesc(user, begin, end).stream().map(this::toExpenseResponse).toList();
    }

    private List<ExpenseResponse> fetchExpensesWithTimeFilterNoBegin(User user, LocalDate end) {
        return expenseRepository.findByUserAndExpenseDateLessThanEqualOrderByExpenseDateDesc(user, end).stream().map(this::toExpenseResponse).toList();
    }

    private List<ExpenseResponse> fetchExpensesWithTimeFilterNoEnd(User user, LocalDate begin) {
        return expenseRepository.findByUserAndExpenseDateGreaterThanEqualOrderByExpenseDateDesc(user, begin).stream().map(this::toExpenseResponse).toList();
    }

    private List<ExpenseResponse> fetchAllExpenses(User user) {
        return expenseRepository.findByUserOrderByExpenseDateDesc(user).stream().map(this::toExpenseResponse).toList();
    }

    private void rejectFutureDate(LocalDate expenseDate) {
        if (expenseDate.isAfter(LocalDate.now(clock))) {
            throw new ExpenseDateInFutureException(EXPENSE_DATE_IN_FUTURE);
        }
    }

    private void rejectTimeNotInOrder(LocalDate begin, LocalDate end) {
        if (end.isBefore(begin)) {
            throw new TimeNotInOrderException(TIME_NOT_IN_ORDER);
        }
    }
}
