package com.mahesh.expenses.notification;


import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** Remembers which notification ids were already sent: the consumer's idempotency record. */

@Repository
public class ProcessedNotifications {

    private final JdbcClient jdbc;

    public ProcessedNotifications(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Inserts the id; returns false if it was already there. ON CONFLICT DO NOTHING makes the check and the
     * insert one atomic statement, so two consumers racing on the same message can't both win.
     */
    public boolean markProcessed(UUID id) {
        return jdbc.sql("INSERT INTO PROCESSED_NOTIFICATIONS (id) VALUES (:id) ON CONFLICT (id) DO NOTHING")
                .param("id", id)
                .update() == 1;
    }
}
