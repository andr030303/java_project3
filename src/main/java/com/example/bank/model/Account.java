package com.example.bank.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Сущность банковского счёта с поддержкой потокобезопасных операций.
 */
public class Account {
    private final String id;
    private final String owner;
    private BigDecimal balance;
    private final ReentrantLock lock = new ReentrantLock();

    /**
     * Создаёт счёт с заданным идентификатором, владельцем и начальным балансом.
     *
     * @param id             уникальный идентификатор счёта
     * @param owner          имя владельца
     * @param initialBalance начальный баланс (не может быть отрицательным)
     */
    public Account(String id, String owner, BigDecimal initialBalance) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
        Objects.requireNonNull(initialBalance, "initialBalance must not be null");
        if (initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Initial balance cannot be negative");
        }
        this.balance = initialBalance;
    }

    public String getId() {
        return id;
    }

    public String getOwner() {
        return owner;
    }

    public ReentrantLock getLock() {
        return lock;
    }

    /**
     * Возвращает текущий баланс счёта под блокировкой.
     */
    public BigDecimal getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Устанавливает баланс (используется при восстановлении из снапшота).
     */
    public void restoreBalance(BigDecimal newBalance) {
        lock.lock();
        try {
            if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Balance cannot be negative");
            }
            this.balance = newBalance;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Пополняет счёт. Вызывающая сторона должна удерживать {@link #lock}.
     */
    public void depositUnlocked(BigDecimal amount) {
        validatePositive(amount);
        this.balance = this.balance.add(amount);
    }

    /**
     * Списывает средства со счёта. Вызывающая сторона должна удерживать {@link #lock}.
     */
    public void withdrawUnlocked(BigDecimal amount) {
        validatePositive(amount);
        if (this.balance.compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient funds on account " + id);
        }
        this.balance = this.balance.subtract(amount);
    }

    private void validatePositive(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }
}
