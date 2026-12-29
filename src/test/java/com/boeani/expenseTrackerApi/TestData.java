package com.boeani.expenseTrackerApi;

import com.boeani.expenseTrackerApi.entities.Category;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class TestData {
    public static final String TEST_EMAIL = "max@x.at";
    public static final String OTHER_USER_EMAIL = "maria@y.at";
    public static final String TEST_PASSWORD = "12345678";
    public static final BigDecimal TEST_AMOUNT = new BigDecimal("100.00");
    public static final BigDecimal NEW_TEST_AMOUNT = new BigDecimal("50.00");
    public static final BigDecimal SMALLEST_NEGATIVE_AMOUNT = new BigDecimal("-0.01");
    public static final Category TEST_CATEGORY = Category.GROCERIES;
    public static final Category NEW_TEST_CATEGORY = Category.CLOTHING;
    public static final String TEST_DESCRIPTION = "Test description";
    public static final String NEW_TEST_DESCRIPTION = "New Test description";
    public static final LocalDate TEST_DATE = LocalDate.of(2026, 10, 1);
    public static final LocalDate NEW_TEST_DATE = LocalDate.of(2026, 9, 30);
    public static final Long NONEXISTENT_EXPENSE_ID = Long.MAX_VALUE;

    public static final int ONE_DAY = 1;
    public static final int TWO_DAYS = 2;
    public static final int SEVEN_DAYS = 7;
    public static final int FOURTEEN_DAYS = 14;
    public static final int THIRTY_DAYS = 30;
    public static final int SIXTY_DAYS = 60;
    public static final int NINETY_DAYS = 90;
    public static final int ONE_HUNDRED_TWENTY_DAYS = 120;

    public static final String INVALID_DATE = "2026-09-31";

    private TestData() {
    }
}
