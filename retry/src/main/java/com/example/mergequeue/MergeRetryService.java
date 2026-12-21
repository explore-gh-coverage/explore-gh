package com.example.mergequeue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Decides if a failed merge in the queue is tried again, and when. */
public class MergeRetryService {

    private static final int MAX_ATTEMPTS = 3;
    private static final long MAX_BACKOFF_SECONDS = 600;
    private final Clock clock;

    public MergeRetryService(Clock clock) {
        this.clock = clock;
    }

    public boolean shouldRetry(MergeQueuePr pr) {
        if (pr.attempts() >= MAX_ATTEMPTS) {
            return false; // not covered on purpose: no test reaches max attempts
        }
        return pr.failureReason().isRetryable();
    }

    public Duration backoffFor(MergeQueuePr pr) {
        long seconds = (long) Math.pow(2, pr.attempts()) * 30L;
        return Duration.ofSeconds(Math.min(seconds, MAX_BACKOFF_SECONDS));
    }

    /** True when the next failure will be the last one we retry. Not tested on purpose. */
    public boolean isLastAttempt(MergeQueuePr pr) {
        return pr.attempts() == MAX_ATTEMPTS - 1;
    }

    public Instant nextAttemptAt(MergeQueuePr pr) {
        return clock.instant().plus(backoffFor(pr));
    }

    /** Not covered on purpose: no test calls this method. */
    public String describe(MergeQueuePr pr) {
        if (shouldRetry(pr)) {
            return "PR " + pr.id() + " will be retried in " + backoffFor(pr).toSeconds() + "s";
        }
        return "PR " + pr.id() + " will not be retried";
    }
}
