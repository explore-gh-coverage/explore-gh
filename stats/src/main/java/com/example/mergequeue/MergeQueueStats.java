package com.example.mergequeue;

import java.util.List;

/** Simple numbers about the PRs waiting in the merge queue. */
public class MergeQueueStats {

    private final MergeRetryService retryService;

    public MergeQueueStats(MergeRetryService retryService) {
        this.retryService = retryService;
    }

    /** How many PRs will be tried again. */
    public long retryableCount(List<MergeQueuePr> prs) {
        return prs.stream().filter(retryService::shouldRetry).count();
    }

    /** Share of PRs that will be tried again, from 0 to 100. Not tested on purpose. */
    public double retryablePercent(List<MergeQueuePr> prs) {
        if (prs.isEmpty()) {
            return 0;
        }
        return retryableCount(prs) * 100.0 / prs.size();
    }

    /** The PR with the most failed attempts. Not tested on purpose. */
    public MergeQueuePr mostAttempts(List<MergeQueuePr> prs) {
        MergeQueuePr worst = null;
        for (MergeQueuePr pr : prs) {
            if (worst == null || pr.attempts() > worst.attempts()) {
                worst = pr;
            }
        }
        return worst;
    }
}
