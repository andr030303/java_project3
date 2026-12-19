package com.example.bank.exception;

/**
 * Исключение, выбрасываемое при недостатке средств для списания или перевода.
 */
public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
