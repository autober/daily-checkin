package com.dailycheckin.app;

import java.util.Calendar;
import java.util.GregorianCalendar;

/** Run with javac/java; no Android runtime or external test dependencies needed. */
public final class BillScheduleTest {
    public static void main(String[] args) {
        Calendar first = new GregorianCalendar(2026, Calendar.DECEMBER, 1);
        check(BillSchedule.due(first, true, true, "", ""), "first of month is due");
        check(!BillSchedule.due(first, false, true, "", ""), "disabled bill is not due");
        check(!BillSchedule.due(first, true, false, "", ""), "incomplete details are not due");
        check(!BillSchedule.due(first, true, true, "2026-12", ""), "no second automatic attempt");
        check(!BillSchedule.due(first, true, true, "", "2026-12"), "manual paid record suppresses preparation");
        check(BillSchedule.due(first, true, true, "2026-11", "2026-11"), "previous month does not suppress");
        first.set(Calendar.DAY_OF_MONTH, 2);
        check(!BillSchedule.due(first, true, true, "", ""), "not scheduled on second day");
        first.set(2027, Calendar.JANUARY, 1);
        check(BillSchedule.due(first, true, true, "2026-12", "2026-12"), "year rollover becomes due");
        check(BillSchedule.month(first).equals("2027-01"), "month key includes year and padded month");
        first.set(2028, Calendar.FEBRUARY, 29);
        check(!BillSchedule.due(first, true, true, "", ""), "leap day is not due");
        first.add(Calendar.DAY_OF_MONTH, 1);
        check(BillSchedule.due(first, true, true, "2028-02", ""), "month after leap day becomes due");
        boolean[] both = {true, true};
        check(BillSchedule.next(-1, both, new String[]{"", ""}, "2027-01") == 0, "first bill goes first");
        check(BillSchedule.next(0, both, new String[]{"2027-01", ""}, "2027-01") == 1, "paid bill leads to the second");
        check(BillSchedule.next(1, both, new String[]{"", "2027-01"}, "2027-01") == 0, "second paid early leads back to the first");
        check(BillSchedule.next(1, both, new String[]{"2027-01", "2027-01"}, "2027-01") == -1, "all paid: nothing left");
        check(BillSchedule.next(-1, both, new String[]{"2026-12", "2026-12"}, "2027-01") == 0, "last month's payment does not count");
        check(BillSchedule.next(0, new boolean[]{true, false}, new String[]{"2027-01", ""}, "2027-01") == -1, "empty second bill is skipped");
        boolean[] three = {true, true, true};
        check(BillSchedule.next(1, three, new String[]{"2027-01", "2027-01", ""}, "2027-01") == 2, "second paid leads to the third");
        check(BillSchedule.next(2, three, new String[]{"2027-01", "2027-01", "2027-01"}, "2027-01") == -1, "all three paid: stop");
        String[] unpaid = {"", "", ""};
        check(BillSchedule.next(-1, three, new boolean[]{false, true, true}, unpaid, "2027-01") == 1, "paused first bill is skipped");
        check(BillSchedule.next(0, three, new boolean[]{true, false, true}, unpaid, "2027-01") == 2, "next bill skips paused middle slot");
        check(BillSchedule.next(1, three, new boolean[]{true, true, false}, unpaid, "2027-01") == 0, "paused last bill wraps to first");
        check(BillSchedule.next(-1, three, new boolean[]{false, false, false}, unpaid, "2027-01") == -1, "all paused means no preparation");
        check(BillSchedule.next(-1, three, new boolean[]{true, true, true}, unpaid, "2027-01") == 0, "reenabling makes unpaid bill eligible");
        check(unpaid[0].equals("") && unpaid[1].equals("") && unpaid[2].equals(""), "pausing never records payment");
        check(BillSchedule.next(-1, three, new boolean[]{false, true, true}, new String[]{"", "2027-01", ""}, "2027-01") == 2, "skip paused and already paid bills");
        check(BillSchedule.next(-1, new boolean[]{false, true, true}, new boolean[]{true, false, false}, unpaid, "2027-01") == -1, "unconfigured enabled slot is not eligible");
        System.out.println("27 monthly scheduling checks passed");
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
