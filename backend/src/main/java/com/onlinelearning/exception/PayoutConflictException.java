package com.onlinelearning.exception;

public class PayoutConflictException extends RuntimeException {
    public PayoutConflictException(String message) {
        super(message);
    }
}
