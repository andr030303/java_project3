package com.example.bank.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Запись журнала о выполненной банковской транзакции.
 */
public class Transaction {
    private final String id;
    private final TransactionType type;
    private final String sourceAccountId;
    private final String targetAccountId;
    private final BigDecimal amount;
    private final Instant timestamp;
    private final boolean committed;

    public Transaction(String id,
                       TransactionType type,
                       String sourceAccountId,
                       String targetAccountId,
                       BigDecimal amount,
                       Instant timestamp,
                       boolean committed) {
        this.id = Objects.requireNonNull(id);
        this.type = Objects.requireNonNull(type);
        this.sourceAccountId = sourceAccountId;
        this.targetAccountId = targetAccountId;
        this.amount = Objects.requireNonNull(amount);
        this.timestamp = Objects.requireNonNull(timestamp);
        this.committed = committed;
    }

    public String getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
    }

    public String getSourceAccountId() {
        return sourceAccountId;
    }

    public String getTargetAccountId() {
        return targetAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public boolean isCommitted() {
        return committed;
    }

    /**
     * Сериализует транзакцию в строку для append-only журнала.
     */
    public String toLogLine() {
        return String.join("|",
                id,
                type.name(),
                sourceAccountId == null ? "" : sourceAccountId,
                targetAccountId == null ? "" : targetAccountId,
                amount.toPlainString(),
                timestamp.toString(),
                Boolean.toString(committed));
    }

    /**
     * Восстанавливает транзакцию из строки журнала. Возвращает {@code null}, если строка повреждена.
     */
    public static Transaction fromLogLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length != 7) {
            return null;
        }
        try {
            return new Transaction(
                    parts[0],
                    TransactionType.valueOf(parts[1]),
                    parts[2].isEmpty() ? null : parts[2],
                    parts[3].isEmpty() ? null : parts[3],
                    new BigDecimal(parts[4]),
                    Instant.parse(parts[5]),
                    Boolean.parseBoolean(parts[6])
            );
        } catch (RuntimeException ex) {
            return null;
        }
    }

    @Override
    public String toString() {
        return String.format("[%s] %s %s -> %s : %s (committed=%s)",
                timestamp, type, sourceAccountId, targetAccountId, amount, committed);
    }
}
