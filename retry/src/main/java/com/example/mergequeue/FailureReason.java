package com.example.mergequeue;

/** Why a merge failed. */
public enum FailureReason {
    NETWORK(true),
    TIMEOUT(true),
    MERGE_CONFLICT(false),
    BUILD_FAILED(false);

    private final boolean retryable;

    FailureReason(boolean retryable) {
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
