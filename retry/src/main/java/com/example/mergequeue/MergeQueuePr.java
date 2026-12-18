package com.example.mergequeue;

/** A pull request waiting in the merge queue. */
public record MergeQueuePr(String id, int attempts, FailureReason failureReason) {

    /** Returns a copy with one more failed attempt. */
    public MergeQueuePr withFailure(FailureReason reason) {
        return new MergeQueuePr(id, attempts + 1, reason);
    }
}
