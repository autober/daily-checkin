package com.dailycheckin.app;

/** Explicit notification approval; waiting never constitutes consent. */
final class RunApproval {
    static boolean pending(String today, String promptDate, String promptId) {
        return today.equals(promptDate) && !promptId.isEmpty();
    }

    static boolean matches(String today, String promptDate, String promptId, String suppliedId) {
        return pending(today, promptDate, promptId) && promptId.equals(suppliedId);
    }

    static boolean fresh(long approvedAt, long now) {
        return approvedAt > 0 && now >= approvedAt && now - approvedAt <= 120_000;
    }
}
