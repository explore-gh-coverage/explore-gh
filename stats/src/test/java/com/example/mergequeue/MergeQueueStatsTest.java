package com.example.mergequeue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

class MergeQueueStatsTest {

    private final MergeQueueStats stats = new MergeQueueStats(new MergeRetryService(Clock.systemUTC()));

    // Added on main only, to act as "another MR merged into main" (coverage experiment Q2).
    @Test
    void describesRetryAndNoRetry() {
        MergeRetryService service = new MergeRetryService(Clock.systemUTC());
        assertEquals("PR PR-1 will be retried in 60s",
                service.describe(new MergeQueuePr("PR-1", 1, FailureReason.NETWORK)));
        assertEquals("PR PR-2 will not be retried",
                service.describe(new MergeQueuePr("PR-2", 1, FailureReason.MERGE_CONFLICT)));
    }

    @Test
    void countsRetryablePrs() {
        List<MergeQueuePr> prs = List.of(
                new MergeQueuePr("PR-1", 1, FailureReason.NETWORK),
                new MergeQueuePr("PR-2", 1, FailureReason.MERGE_CONFLICT),
                new MergeQueuePr("PR-3", 2, FailureReason.TIMEOUT));
        assertEquals(2, stats.retryableCount(prs));
    }

    @Test
    void percentIsZeroForEmptyQueue() {
        assertEquals(0, stats.retryablePercent(List.of()));
    }
}
