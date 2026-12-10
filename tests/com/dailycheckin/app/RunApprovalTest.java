package com.dailycheckin.app;

public final class RunApprovalTest {
    private static int checks;

    public static void main(String[] args) {
        String today = "2026-12-10";
        check(RunApproval.pending(today, today, "current"), "unanswered current prompt remains pending");
        check(!RunApproval.matches(today, today, "current", null), "ignoring the prompt is not approval");
        check(!RunApproval.matches(today, today, "current", ""), "empty action is not approval");
        check(!RunApproval.matches(today, today, "current", "previous"), "stale action rejected");
        check(RunApproval.matches(today, today, "current", "current"), "explicit matching action accepted");
        check(!RunApproval.matches(today, "2026-12-09", "current", "current"), "yesterday's prompt rejected");
        check(!RunApproval.matches(today, "", "", "current"), "consumed prompt cannot approve again");
        check(!RunApproval.pending(today, today, ""), "missing token is not a pending prompt");
        check(RunApproval.fresh(1000, 1000), "immediate service connection accepted");
        check(RunApproval.fresh(1000, 121000), "approval at two-minute boundary accepted");
        check(!RunApproval.fresh(1000, 121001), "delayed service start requires new approval");
        check(!RunApproval.fresh(2000, 1000), "future approval timestamp rejected");
        check(!RunApproval.fresh(0, 1000), "no approval cannot start service run");
        System.out.println(checks + " explicit approval checks passed");
    }

    private static void check(boolean passed, String message) {
        checks++;
        if (!passed) throw new AssertionError(message);
    }
}
