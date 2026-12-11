package com.dailycheckin.app;

/** History contains fixed codes and timestamps, never text read from another app. */
final class HistoryEntry {
    static final long RETENTION_MS = 7L * 24 * 60 * 60 * 1000;
    static final int LIMIT = 100;
    final String id, task, outcome;
    final long started, updated;

    HistoryEntry(String id, String task, String outcome, long started, long updated) {
        this.id = id; this.task = task; this.outcome = outcome;
        this.started = started; this.updated = updated;
    }

    static boolean validTask(String task) {
        return task != null && task.matches("daily_(shopee|starbucks|shopeepay)|bill_(tnb|unifi|water|1|2|3)");
    }

    static boolean validOutcome(String code) {
        return code != null && code.matches("running|auth|done|missing|timeout|auth_timeout|locked|interrupted|bill_ready|bill_error|fill_failed");
    }

    static boolean retained(long timestamp, long now) {
        return timestamp > 0 && timestamp <= now && now - timestamp <= RETENTION_MS;
    }

    String visibleOutcome(String activeId) {
        return (outcome.equals("running") || outcome.equals("auth")) && !id.equals(activeId) ? "interrupted" : outcome;
    }

    static String taskLabel(String task) {
        switch (task) {
            case "daily_shopee": return "Shopee";
            case "daily_starbucks": return "Starbucks";
            case "daily_shopeepay": return "ShopeePay";
            case "bill_tnb": return "TNB bill";
            case "bill_unifi": return "Unifi bill";
            case "bill_water": return "Indah Water bill";
            case "bill_1": return "Bill 1";
            case "bill_2": return "Bill 2";
            case "bill_3": return "Bill 3";
            default: return "Task";
        }
    }

    static String title(String code) {
        switch (code) {
            case "running": return "In progress";
            case "auth": return "Waiting for fingerprint";
            case "done": return "Checked in";
            case "missing": return "App not installed";
            case "timeout": return "Could not finish";
            case "auth_timeout": return "Fingerprint not completed";
            case "locked": return "Paused: phone locked";
            case "interrupted": return "Run interrupted";
            case "bill_ready": return "Bill ready for review";
            case "bill_error": return "Bill lookup needs attention";
            case "fill_failed": return "Could not fill bill details";
            default: return "Needs attention";
        }
    }

    static String detail(String code) {
        switch (code) {
            case "running": return "The helper is working on this task.";
            case "auth": return "Authenticate on your phone to continue. No PIN or fingerprint is entered for you.";
            case "done": return "The app displayed its check-in confirmation.";
            case "missing": return "Install the supported Malaysian app, sign in, then try again.";
            case "timeout": return "The expected screen or confirmation was not found in time. The app layout, a popup or loading may have changed. Open the app and check before retrying.";
            case "auth_timeout": return "Authentication was not completed in time. Unlock your phone and try again when ready.";
            case "locked": return "The phone locked before this task finished. It has not been recorded as completed.";
            case "interrupted": return "The helper stopped before confirming the result. Check the official app before retrying.";
            case "bill_ready": return "Check Bill pressed. Review the details and amount, then confirm and pay manually in ShopeePay. Payment is not confirmed.";
            case "bill_error": return "Check Bill was pressed, but the form remained open. Check ShopeePay for an error and continue manually. Payment is not confirmed.";
            case "fill_failed": return "Could not safely complete the JomPAY fields. Check the bill details and continue manually. Payment is not confirmed.";
            default: return "Open the official app and check the result.";
        }
    }

    /** One short instruction for the history list; empty when there is nothing to do. */
    static String nextStep(String code) {
        switch (code) {
            case "auth": return "Use your fingerprint to continue.";
            case "missing": return "Install the app and sign in, then try again.";
            case "timeout": return "Open the app and check in yourself, or try again.";
            case "auth_timeout": return "Unlock your phone and try again.";
            case "locked": return "Keep the phone unlocked and try again.";
            case "interrupted": return "Open the app to check, then try again.";
            case "bill_ready": return "Review and pay in ShopeePay. Payment is not confirmed.";
            case "bill_error": return "Check ShopeePay for an error. Payment is not confirmed.";
            case "fill_failed": return "Check the bill details, or fill in ShopeePay yourself. Payment is not confirmed.";
            default: return "";
        }
    }

    /** "attention", "running", "ok" or "none" for one day's entries, newest first. A later success clears an earlier failure. */
    static String dayState(java.util.List<HistoryEntry> newestFirst, String activeId) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        String state = "none";
        for (HistoryEntry e : newestFirst) {
            if (!seen.add(e.task)) continue;
            String outcome = e.visibleOutcome(activeId);
            if (needsAttention(outcome)) return "attention";
            if (outcome.equals("running") || outcome.equals("auth")) state = "running";
            else if (state.equals("none")) state = "ok";
        }
        return state;
    }

    static boolean needsAttention(String code) {
        return !(code.equals("running") || code.equals("auth") || code.equals("done") || code.equals("bill_ready"));
    }
}
