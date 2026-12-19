package com.example.bank.exception;

/**
 * Исключение, выбрасываемое при обращении к несуществующему счёту.
 */
public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(String message) {
        super(message);
    }
}
