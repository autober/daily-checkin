package com.dailycheckin.app;

import java.util.Calendar;
import java.util.Locale;

/** Pure date policy for monthly preparation and the manual payment record. */
final class BillSchedule {
    static String month(Calendar date) {
        return String.format(Locale.US, "%04d-%02d", date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1);
    }

    /** First bill set up and not yet marked paid this month, after the given one; -1 when none is left. */
    static int next(int after, boolean[] configured, String[] paid, String month) {
        return next(after, configured, configured, paid, month);
    }

    /** Paused bills are skipped without changing their payment records. */
    static int next(int after, boolean[] configured, boolean[] enabled, String[] paid, String month) {
        for (int k = 1; k <= configured.length; k++) {
            int i = Math.floorMod(after + k, configured.length);
            if (configured[i] && enabled[i] && !month.equals(paid[i])) return i;
        }
        return -1;
    }

    static boolean due(Calendar date, boolean enabled, boolean configured, String attempted, String paid) {
        String month = month(date);
        return enabled && configured && date.get(Calendar.DAY_OF_MONTH) == 1
                && !month.equals(attempted) && !month.equals(paid);
    }
}
