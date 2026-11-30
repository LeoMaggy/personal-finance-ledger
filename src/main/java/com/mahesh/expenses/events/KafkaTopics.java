package com.mahesh.expenses.events;

public final class KafkaTopics {

    public static final String TRANSACTIONS = "ledger.transactions.v1";
    public static final String NOTIFICATIONS = "ledger.notifications.v1";
    public static final String DLT_SUFFIX = ".DLT";

    private KafkaTopics() {
        // prevent instantiation
    }
}
