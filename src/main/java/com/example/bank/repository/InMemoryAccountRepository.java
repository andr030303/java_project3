package com.example.bank.repository;

import com.example.bank.model.Account;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Потокобезопасная in-memory реализация {@link AccountRepository}.
 */
public class InMemoryAccountRepository implements AccountRepository {
    private final ConcurrentMap<String, Account> accounts = new ConcurrentHashMap<>();

    @Override
    public Account save(Account account) {
        accounts.put(account.getId(), account);
        return account;
    }

    @Override
    public Optional<Account> findById(String id) {
        return Optional.ofNullable(accounts.get(id));
    }

    @Override
    public Collection<Account> findAll() {
        return Collections.unmodifiableCollection(accounts.values());
    }
}
