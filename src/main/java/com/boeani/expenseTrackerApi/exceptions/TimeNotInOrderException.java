package com.boeani.expenseTrackerApi.exceptions;

public class TimeNotInOrderException extends RuntimeException {
    public TimeNotInOrderException(String message) {
        super(message);
    }
}
