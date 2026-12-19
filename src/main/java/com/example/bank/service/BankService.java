package com.example.bank.service;

import com.example.bank.dao.TransactionDao;
import com.example.bank.exception.AccountNotFoundException;
import com.example.bank.exception.InsufficientFundsException;
import com.example.bank.iterator.TransactionIterator;
import com.example.bank.model.Account;
import com.example.bank.model.Transaction;
import com.example.bank.model.TransactionType;
import com.example.bank.repository.AccountRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Бизнес-логика банка: операции со счетами, синхронизация, аудит и восстановление.
 */
public class BankService {
    private final AccountRepository accountRepository;
    private final TransactionDao transactionDao;

    public BankService(AccountRepository accountRepository, TransactionDao transactionDao) {
        this.accountRepository = accountRepository;
        this.transactionDao = transactionDao;
    }

    public Account createAccount(String id, String owner, BigDecimal initialBalance) {
        Account account = new Account(id, owner, initialBalance);
        accountRepository.save(account);
        transactionDao.saveSnapshot(accountRepository.findAll());
        return account;
    }

    public void deposit(String accountId, BigDecimal amount) {
        Account account = getAccountOrThrow(accountId);
        account.getLock().lock();
        try {
            account.depositUnlocked(amount);
            Transaction tx = new Transaction(
                    UUID.randomUUID().toString(),
                    TransactionType.DEPOSIT,
                    null,
                    accountId,
                    amount,
                    Instant.now(),
                    true
            );
            transactionDao.append(tx);
        } finally {
            account.getLock().unlock();
        }
    }

    public void withdraw(String accountId, BigDecimal amount) {
        Account account = getAccountOrThrow(accountId);
        account.getLock().lock();
        try {
            if (account.getBalance().compareTo(amount) < 0) {
                throw new InsufficientFundsException("Insufficient funds on account " + accountId);
            }
            account.withdrawUnlocked(amount);
            Transaction tx = new Transaction(
                    UUID.randomUUID().toString(),
                    TransactionType.WITHDRAW,
                    accountId,
                    null,
                    amount,
                    Instant.now(),
                    true
            );
            transactionDao.append(tx);
        } finally {
            account.getLock().unlock();
        }
    }

    /**
     * Потокобезопасный перевод между счетами с упорядоченным захватом блокировок.
     */
    public boolean transfer(String sourceId, String targetId, BigDecimal amount) {
        if (sourceId.equals(targetId)) {
            return false;
        }
        Account source = getAccountOrThrow(sourceId);
        Account target = getAccountOrThrow(targetId);

        Account first = source.getId().compareTo(target.getId()) < 0 ? source : target;
        Account second = first == source ? target : source;

        first.getLock().lock();
        try {
            second.getLock().lock();
            try {
                if (source.getBalance().compareTo(amount) < 0) {
                    return false;
                }
                source.withdrawUnlocked(amount);
                target.depositUnlocked(amount);

                Transaction tx = new Transaction(
                        UUID.randomUUID().toString(),
                        TransactionType.TRANSFER,
                        sourceId,
                        targetId,
                        amount,
                        Instant.now(),
                        true
                );
                transactionDao.append(tx);
                return true;
            } finally {
                second.getLock().unlock();
            }
        } finally {
            first.getLock().unlock();
        }
    }

    public BigDecimal getTotalBalance() {
        BigDecimal total = BigDecimal.ZERO;
        for (Account account : accountRepository.findAll()) {
            total = total.add(account.getBalance());
        }
        return total;
    }

    public void saveSnapshot() {
        transactionDao.saveSnapshot(accountRepository.findAll());
    }

    public TransactionIterator transactionIterator() {
        List<Transaction> all = transactionDao.findAll();
        return new TransactionIterator(all);
    }

    /**
     * Восстанавливает состояние счетов из снапшота и применяет закоммиченные записи журнала.
     */
    public void recover() {
        for (String line : transactionDao.loadSnapshotLines()) {
            String[] parts = line.split("\\|", -1);
            if (parts.length == 3) {
                Account acc = new Account(parts[0], parts[1], new BigDecimal(parts[2]));
                accountRepository.save(acc);
            }
        }
        for (Transaction tx : transactionDao.findAll()) {
            if (!tx.isCommitted()) {
                continue;
            }
            if (tx.getType() == TransactionType.DEPOSIT && tx.getTargetAccountId() != null) {
                accountRepository.findById(tx.getTargetAccountId())
                        .ifPresent(a -> a.restoreBalance(a.getBalance().add(tx.getAmount())));
            } else if (tx.getType() == TransactionType.WITHDRAW && tx.getSourceAccountId() != null) {
                accountRepository.findById(tx.getSourceAccountId())
                        .ifPresent(a -> {
                            BigDecimal next = a.getBalance().subtract(tx.getAmount());
                            if (next.compareTo(BigDecimal.ZERO) >= 0) {
                                a.restoreBalance(next);
                            } else {
                                System.err.println("Пропущена транзакция при восстановлении (недостаточно средств): " + tx.getId());
                            }
                        });
            } else if (tx.getType() == TransactionType.TRANSFER
                    && tx.getSourceAccountId() != null
                    && tx.getTargetAccountId() != null) {
                accountRepository.findById(tx.getSourceAccountId())
                        .ifPresent(s -> accountRepository.findById(tx.getTargetAccountId()).ifPresent(t -> {
                            BigDecimal nextSource = s.getBalance().subtract(tx.getAmount());
                            if (nextSource.compareTo(BigDecimal.ZERO) < 0) {
                                System.err.println("Пропущен перевод при восстановлении (недостаточно средств): " + tx.getId());
                                return;
                            }
                            s.restoreBalance(nextSource);
                            t.restoreBalance(t.getBalance().add(tx.getAmount()));
                        }));
            }
        }
    }
    private Account getAccountOrThrow(String id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + id));
    }
}
