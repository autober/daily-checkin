package com.dailycheckin.app;

public final class HistoryEntryTest {
    private static int checks;
    public static void main(String[] args) {
        long now = 2000000000L;
        check(HistoryEntry.retained(now, now), "current attempt retained");
        check(HistoryEntry.retained(now - HistoryEntry.RETENTION_MS, now), "seven-day boundary retained");
        check(!HistoryEntry.retained(now - HistoryEntry.RETENTION_MS - 1, now), "older attempts removed");
        check(!HistoryEntry.retained(now + 1, now), "future timestamp rejected");
        check(!HistoryEntry.retained(0, now), "missing timestamp rejected");
        check(HistoryEntry.validTask("daily_shopee"), "known app allowed");
        check(HistoryEntry.validTask("bill_water"), "known bill allowed");
        check(!HistoryEntry.validTask("bill_custom_account"), "arbitrary details rejected");
        check(!HistoryEntry.validTask("daily_shopee\nprivate"), "extra text rejected");
        check(!HistoryEntry.validOutcome("Failed: raw screen text"), "raw screen text rejected");
        check(!HistoryEntry.validOutcome("paid"), "payment success never inferred");
        for (String code : new String[]{"running", "auth", "done", "missing", "timeout", "auth_timeout", "locked", "interrupted", "bill_ready", "bill_error", "fill_failed"}) {
            check(HistoryEntry.validOutcome(code), "known outcome allowed");
            check(!HistoryEntry.title(code).isEmpty() && !HistoryEntry.detail(code).isEmpty(), "outcome explained");
        }
        HistoryEntry active = new HistoryEntry("active", "daily_shopee", "running", now, now);
        check(active.visibleOutcome("active").equals("running"), "active attempt in progress");
        check(active.visibleOutcome("").equals("interrupted"), "lost service treated as interrupted");
        HistoryEntry auth = new HistoryEntry("active", "daily_shopeepay", "auth", now, now);
        check(auth.visibleOutcome(null).equals("interrupted"), "abandoned authentication interrupted");
        HistoryEntry ready = new HistoryEntry("active", "bill_tnb", "bill_ready", now, now);
        check(ready.visibleOutcome("").equals("bill_ready"), "completed preparation preserved");
        check(HistoryEntry.detail("bill_ready").contains("Payment is not confirmed"), "preparation is not payment");
        check(HistoryEntry.needsAttention("bill_error"), "bill lookup errors need attention");
        check(!HistoryEntry.needsAttention("done"), "confirmed daily result is successful");
        HistoryEntry failed = new HistoryEntry("a", "daily_shopee", "timeout", now, now);
        HistoryEntry retried = new HistoryEntry("b", "daily_shopee", "done", now, now);
        check(HistoryEntry.dayState(java.util.Collections.emptyList(), null).equals("none"), "empty day");
        check(HistoryEntry.dayState(java.util.Arrays.asList(retried, failed), null).equals("ok"), "later success clears failure");
        check(HistoryEntry.dayState(java.util.Arrays.asList(ready, failed), null).equals("attention"), "one failed app flags the day");
        check(HistoryEntry.dayState(java.util.Arrays.asList(retried, auth), "active").equals("running"), "active run shown");
        check(HistoryEntry.nextStep("done").isEmpty(), "nothing to do after success");
        for (String code : new String[]{"missing", "timeout", "auth_timeout", "locked", "interrupted", "bill_error", "fill_failed"})
            check(!HistoryEntry.nextStep(code).isEmpty(), "failure has a next step");
        check(HistoryEntry.nextStep("bill_ready").contains("Payment is not confirmed"), "history never implies payment");
        System.out.println(checks + " history policy checks passed");
    }
    private static void check(boolean result, String message) {
        checks++;
        if (!result) throw new AssertionError(message);
    }
}
