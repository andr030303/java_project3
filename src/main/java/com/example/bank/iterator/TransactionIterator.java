package com.example.bank.iterator;

import com.example.bank.model.Transaction;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Итератор по журналу транзакций (паттерн Iterator).
 */
public class TransactionIterator implements Iterator<Transaction> {
    private final List<Transaction> snapshot;
    private int cursor = 0;

    public TransactionIterator(List<Transaction> transactions) {
        this.snapshot = transactions;
    }

    @Override
    public boolean hasNext() {
        return cursor < snapshot.size();
    }

    @Override
    public Transaction next() {
        if (!hasNext()) {
            throw new NoSuchElementException("No more transactions");
        }
        return snapshot.get(cursor++);
    }
}
