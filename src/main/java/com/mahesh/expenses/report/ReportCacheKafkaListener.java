package com.mahesh.expenses.report;

import com.mahesh.expenses.events.KafkaTopics;
import com.mahesh.expenses.events.TransactionEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

/**
 * Keeps every instance's report cache correct. The group id is random per instance, so each instance is its
 * own consumer group and receives EVERY transaction event (a broadcast), not a share of them.
 * "latest": a freshly started instance has an empty cache, so old events are irrelevant to it.
 */

@Component

@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class ReportCacheKafkaListener {

    private final CacheManager cacheManager;

    public ReportCacheKafkaListener(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @KafkaListener(topics = KafkaTopics.TRANSACTIONS, groupId = "report-cache-${random.uuid}",
            properties = "auto.offset.reset=latest")
    public void onTransactionEvent(TransactionEvent event) {
        Cache cache = cacheManager.getCache(ReportService.MONTHLY_SUMMARY_QUERY);
        if (cache != null) {
            cache.evict(event.userId() + ":" + YearMonth.from(event.date()));   // same key as @Cacheable
        }
    }
}