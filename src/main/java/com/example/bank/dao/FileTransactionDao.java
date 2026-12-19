package com.example.bank.dao;

import com.example.bank.model.Account;
import com.example.bank.model.Transaction;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Файловая реализация {@link TransactionDao} с атомарной записью снапшота через временный файл.
 */
public class FileTransactionDao implements TransactionDao {
    private final Path journalPath;
    private final Path snapshotPath;
    private final Object ioLock = new Object();

    public FileTransactionDao(Path dataDir) {
        this.journalPath = dataDir.resolve("transactions.log");
        this.snapshotPath = dataDir.resolve("accounts.snapshot");
        try {
            Files.createDirectories(dataDir);
            if (!Files.exists(journalPath)) {
                Files.createFile(journalPath);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to initialize storage directory", e);
        }
    }

    @Override
    public void append(Transaction transaction) {
        synchronized (ioLock) {
            try (BufferedWriter writer = Files.newBufferedWriter(
                    journalPath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND)) {
                writer.write(transaction.toLogLine());
                writer.newLine();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to append transaction to log", e);
            }
        }
    }

    @Override
    public List<Transaction> findAll() {
        synchronized (ioLock) {
            if (!Files.exists(journalPath)) {
                return Collections.emptyList();
            }
            List<Transaction> result = new ArrayList<>();
            try (BufferedReader reader = Files.newBufferedReader(journalPath, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    Transaction tx = Transaction.fromLogLine(line);
                    if (tx != null) {
                        result.add(tx);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Failed to read transaction log", e);
            }
            return result;
        }
    }

    @Override
    public void saveSnapshot(Collection<Account> accounts) {
        synchronized (ioLock) {
            Path tempFile = snapshotPath.resolveSibling("accounts.snapshot.tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                for (Account account : accounts) {
                    writer.write(account.getId() + "|" + account.getOwner() + "|" + account.getBalance().toPlainString());
                    writer.newLine();
                }
            } catch (IOException e) {
                throw new IllegalStateException("Failed to write snapshot", e);
            }
            try {
                Files.move(tempFile, snapshotPath,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to commit snapshot atomically", e);
            }
        }
    }

    @Override
    public List<String> loadSnapshotLines() {
        synchronized (ioLock) {
            if (!Files.exists(snapshotPath)) {
                return Collections.emptyList();
            }
            try {
                return Files.readAllLines(snapshotPath, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to read snapshot", e);
            }
        }
    }
}
