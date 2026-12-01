
package com.fati.bank_management.exception;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException() {
        super("Insufficient funds for this withdrawal");
    }
}