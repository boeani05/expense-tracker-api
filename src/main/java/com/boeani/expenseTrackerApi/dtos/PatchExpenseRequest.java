package com.boeani.expenseTrackerApi.dtos;

import com.boeani.expenseTrackerApi.entities.Category;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PatchExpenseRequest(@PositiveOrZero BigDecimal amount, Category category,
                                  String description,
                                  LocalDate expenseDate) {
}
