package com.example.mergequeue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class MergeRetryServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);
    private final MergeRetryService service = new MergeRetryService(clock);

    @Test
    void retriesWhenFailureIsRetryable() {
        MergeQueuePr pr = new MergeQueuePr("PR-1", 1, FailureReason.NETWORK);
        assertTrue(service.shouldRetry(pr));
    }

    @Test
    void doesNotRetryMergeConflicts() {
        MergeQueuePr pr = new MergeQueuePr("PR-2", 1, FailureReason.MERGE_CONFLICT);
        assertFalse(service.shouldRetry(pr));
    }

    @Test
    void backoffDoublesEachAttempt() {
        assertEquals(Duration.ofSeconds(60), service.backoffFor(new MergeQueuePr("PR-3", 1, FailureReason.TIMEOUT)));
        assertEquals(Duration.ofSeconds(120), service.backoffFor(new MergeQueuePr("PR-3", 2, FailureReason.TIMEOUT)));
    }

    @Test
    void nextAttemptIsNowPlusBackoff() {
        MergeQueuePr pr = new MergeQueuePr("PR-4", 0, FailureReason.NETWORK);
        assertEquals(Instant.parse("2026-12-08T10:00:30Z"), service.nextAttemptAt(pr));
    }

    @Test
    void withFailureAddsAnAttempt() {
        MergeQueuePr pr = new MergeQueuePr("PR-5", 0, FailureReason.NETWORK).withFailure(FailureReason.TIMEOUT);
        assertEquals(1, pr.attempts());
        assertEquals(FailureReason.TIMEOUT, pr.failureReason());
    }

    @Test
    void backoffIsCappedAtTenMinutes() {
        assertEquals(Duration.ofSeconds(600), service.backoffFor(new MergeQueuePr("PR-6", 6, FailureReason.NETWORK)));
    }

    @Test
    void lastAttemptIsOneBeforeTheLimit() {
        assertTrue(service.isLastAttempt(new MergeQueuePr("PR-7", 2, FailureReason.NETWORK)));
        assertFalse(service.isLastAttempt(new MergeQueuePr("PR-8", 1, FailureReason.NETWORK)));
    }
}
