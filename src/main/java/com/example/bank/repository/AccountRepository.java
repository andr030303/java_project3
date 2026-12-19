package com.example.bank.repository;

import com.example.bank.model.Account;
import java.util.Collection;
import java.util.Optional;

/**
 * Репозиторий для управления счетами.
 */
public interface AccountRepository {
    Account save(Account account);
    Optional<Account> findById(String id);
    Collection<Account> findAll();
}
