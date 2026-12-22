package com.notifyhub.messaging.outbox;

import com.notifyhub.enums.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findTop20ByStatusOrderByCreatedAtAsc(OutboxStatus status);

    List<OutboxEvent> findByStatusAndProcessingStartedAtBefore(
            OutboxStatus status, LocalDateTime time);

    @Modifying
    @Transactional
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = com.notifyhub.enums.OutboxStatus.PROCESSING,
            e.processingStartedAt = :time,
            e.attempts = e.attempts + 1
        WHERE e.id = :id
        AND e.status = com.notifyhub.enums.OutboxStatus.PENDING
    """)
    int claimEvent(@Param("id") Long id, @Param("time") LocalDateTime time);

    @Modifying
    @Transactional
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = com.notifyhub.enums.OutboxStatus.PUBLISHED,
            e.publishedAt = :publishedAt,
            e.processingStartedAt = NULL,
            e.lastError = NULL
        WHERE e.id = :id
        AND e.status = com.notifyhub.enums.OutboxStatus.PROCESSING
    """)
    int markPublished(@Param("id") Long id, @Param("publishedAt") LocalDateTime publishedAt);

    @Modifying
    @Transactional
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = CASE WHEN e.attempts >= :maxAttempts
                            THEN com.notifyhub.enums.OutboxStatus.FAILED
                            ELSE com.notifyhub.enums.OutboxStatus.PENDING
                       END,
            e.processingStartedAt = NULL,
            e.lastError = :lastError
        WHERE e.id = :id
        AND e.status = com.notifyhub.enums.OutboxStatus.PROCESSING
    """)
    int markPublishFailed(
            @Param("id") Long id,
            @Param("maxAttempts") int maxAttempts,
            @Param("lastError") String lastError
    );

    @Modifying
    @Transactional
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = com.notifyhub.enums.OutboxStatus.PENDING,
            e.processingStartedAt = NULL
        WHERE e.status = com.notifyhub.enums.OutboxStatus.PROCESSING
        AND e.processingStartedAt < :cutoff
        AND e.attempts < :maxAttempts
    """)
    int recoverStaleProcessingEvents(
            @Param("cutoff") LocalDateTime cutoff,
            @Param("maxAttempts") int maxAttempts
    );

    @Modifying
    @Transactional
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = com.notifyhub.enums.OutboxStatus.FAILED,
            e.processingStartedAt = NULL
        WHERE e.status = com.notifyhub.enums.OutboxStatus.PROCESSING
        AND e.processingStartedAt < :cutoff
        AND e.attempts >= :maxAttempts
    """)
    int failExhaustedStaleEvents(
            @Param("cutoff") LocalDateTime cutoff,
            @Param("maxAttempts") int maxAttempts
    );
}