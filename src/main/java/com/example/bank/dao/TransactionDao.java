package com.example.bank.dao;

import com.example.bank.model.Account;
import com.example.bank.model.Transaction;
import java.util.Collection;
import java.util.List;

/**
 * DAO для персистентности журнала транзакций и снапшотов счетов.
 */
public interface TransactionDao {
    void append(Transaction transaction);
    List<Transaction> findAll();
    void saveSnapshot(Collection<Account> accounts);
    List<String> loadSnapshotLines();
}
