package com.boeani.expenseTrackerApi.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(value = EmailAlreadyRegisteredException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void handleEmailAlreadyRegistered() {
    }

    @ExceptionHandler(value = InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    void handleInvalidCredentials() {
    }

    @ExceptionHandler(value = ExpenseDateInFutureException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void handleExpenseDateInFuture() {
    }

    @ExceptionHandler(value = TimeNotInOrderException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void handleTimeNotInOrder() {
    }

    @ExceptionHandler(value = ExpenseNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    void handleExpenseNotFound() {
    }
}
