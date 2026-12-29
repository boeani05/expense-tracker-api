package com.boeani.expenseTrackerApi;

import com.boeani.expenseTrackerApi.dtos.PatchExpenseRequest;
import com.boeani.expenseTrackerApi.dtos.TimeFilter;
import com.boeani.expenseTrackerApi.entities.Category;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

public final class ExpenseTestRequests {

    private static final String ENDPOINT = "/expenses";

    private ExpenseTestRequests() {
    }

    public static MockHttpServletRequestBuilder listExpenses(String jwt) {
        return withJwt(get(ENDPOINT), jwt);
    }

    public static MockHttpServletRequestBuilder createExpense(String jwt, BigDecimal amount, Category category, String description, LocalDate expenseDate) {
        return createExpense(jwt, amount, nameOrNull(category), description, expenseDate);
    }

    public static MockHttpServletRequestBuilder createExpense(String jwt, BigDecimal amount, String category, String description, LocalDate expenseDate) {
        return withExpenseBody(withJwt(post(ENDPOINT), jwt), amount, category, description, expenseDate);
    }

    public static MockHttpServletRequestBuilder deleteExpense(String jwt, Long expenseId) {
        return withJwt(delete(ENDPOINT + "/" + expenseId), jwt);
    }

    public static MockHttpServletRequestBuilder editExpense(String jwt, Long expenseId, PatchExpenseRequest expenseRequest) {
        return withExpenseBody(withJwt(patch(ENDPOINT + "/" + expenseId), jwt), expenseRequest.amount(), nameOrNull(expenseRequest.category()), expenseRequest.description(), expenseRequest.expenseDate());
    }

    public static MockHttpServletRequestBuilder listExpensesWithTimeFilter(String jwt, TimeFilter timeFilter) {
        return listExpensesWithTimeFilter(jwt, timeFilter.name());
    }

    public static MockHttpServletRequestBuilder listExpensesWithTimeFilter(String jwt, TimeFilter timeFilter, LocalDate begin, LocalDate end) {
        return listExpensesWithTimeFilter(jwt, timeFilter, begin.toString(), end.toString());
    }

    public static MockHttpServletRequestBuilder listExpensesWithTimeFilter(String jwt, TimeFilter timeFilter, String begin, String end) {
        return listExpensesWithTimeFilter(jwt, timeFilter.name())
                .queryParam("begin", begin)
                .queryParam("end", end);
    }

    public static MockHttpServletRequestBuilder listExpensesWithTimeFilterNoBegin(String jwt, TimeFilter timeFilter, LocalDate end) {
        return listExpensesWithTimeFilter(jwt, timeFilter.name())
                .queryParam("end", end.toString());
    }

    public static MockHttpServletRequestBuilder listExpensesWithTimeFilterNoEnd(String jwt, TimeFilter timeFilter, LocalDate begin) {
        return listExpensesWithTimeFilter(jwt, timeFilter.name())
                .queryParam("begin", begin.toString());
    }

    public static MockHttpServletRequestBuilder listExpensesWithTimeFilter(String jwt, String timeFilter) {
        return withJwt(get(ENDPOINT), jwt)
                .queryParam("timeFilter", timeFilter);
    }

    private static MockHttpServletRequestBuilder withJwt(MockHttpServletRequestBuilder requestBuilder, String jwt) {
        return requestBuilder.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt);
    }

    private static MockHttpServletRequestBuilder withExpenseBody(MockHttpServletRequestBuilder requestBuilder, BigDecimal amount, String category, String description, LocalDate expenseDate) {
        return requestBuilder
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("""
                        {
                            "amount": %s,
                            "category": %s,
                            "description": %s,
                            "expenseDate": %s
                        }
                        """, amount, quoted(category), quoted(description), quoted(expenseDate)));
    }

    private static String quoted(Object parameter) {
        if (parameter != null) {
            return String.format("\"%s\"", parameter);
        }
        return "null";
    }

    private static String nameOrNull(Category category) {
        return category == null ? null : category.name();
    }
}
