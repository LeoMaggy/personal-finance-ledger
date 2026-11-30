package com.mahesh.expenses.events;

import com.mahesh.expenses.transaction.Transaction;
import com.mahesh.expenses.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * "This happened to a transaction", published to Kafka after the change commits.
 * Plain values only (ids, not entities): a message must make sense outside this application.
 */
public record TransactionEvent(UUID eventId, Kind kind, Long transactionId, Long userId,
                               TransactionType type, BigDecimal amount, Long accountId, Long toAccountId,
                               Long categoryId, LocalDate date, Instant occuredAt) {

    public enum Kind {
        RECORDED, DELETED
    }

    public static TransactionEvent of(Kind kind, Transaction transaction){
        return new TransactionEvent(
                UUID.randomUUID(),
                kind,
                transaction.getId(),
                transaction.getUser().getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getAccount().getId(),
                transaction.getToAccount() != null ? transaction.getToAccount().getId() : null,
                transaction.getCategory() != null ? transaction.getCategory().getId() : null,
                transaction.getTransactionDate(),
                Instant.now()
        );
    }
}
