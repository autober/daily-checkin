package com.dailycheckin.app;

import android.content.Context;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** JomPAY preparation only. Fills the form and presses Check Bill (a lookup); deliberately no confirm/pay action. */
final class MonthlyBill {
    static final CheckInService.Task TASK = new CheckInService.Task("Monthly bill", "com.shopeepay.my", "", new String[]{"", ""});

    static String month() { return BillSchedule.month(Calendar.getInstance()); }
    static String value(Context c, String key) { return CheckInService.prefs(c).getString("bill_" + key, ""); }
    static final int BILLS = 3;

    /** Per-bill value; the first bill keeps the original un-numbered keys. */
    static String value(Context c, int slot, String key) { return value(c, key(slot, key)); }
    static String key(int slot, String key) { return slot == 0 ? key : key + "_bill" + (slot + 1); }
    static boolean configured(Context c, int slot) {
        return !value(c, slot, "biller").isEmpty() && !value(c, slot, "ref1").isEmpty();
    }
    static boolean configured(Context c) {
        for (int i = 0; i < BILLS; i++) if (configured(c, i)) return true;
        return false;
    }
    static boolean isOn(Context c, int slot) {
        return CheckInService.prefs(c).getBoolean("bill_" + key(slot, "on"), true);
    }
    static int next(Context c, int after) {
        boolean[] set = new boolean[BILLS];
        boolean[] enabled = new boolean[BILLS];
        String[] paid = new String[BILLS];
        for (int i = 0; i < BILLS; i++) {
            set[i] = configured(c, i);
            enabled[i] = isOn(c, i);
            paid[i] = value(c, i, "paid_month");
        }
        return BillSchedule.next(after, set, enabled, paid, month());
    }
    /** The user says this bill is paid: record it, then prepare the next unpaid one. */
    static void paid(Context c, int slot, String month) {
        CheckInService.prefs(c).edit().putString("bill_" + key(slot, "paid_month"), month).apply();
        int next = next(c, slot);
        if (next >= 0 && month.equals(month())) CheckInService.prepare(c, next);
    }
    static boolean due(Context c) {
        return BillSchedule.due(Calendar.getInstance(), CheckInService.prefs(c).getBoolean("bill_enabled", false),
                next(c, -1) >= 0, value(c, "attempt_month"), "");
    }

    static final String BILLER = "biller(code)?", REF1 = "(ref|reference)1", REF2 = "(ref|reference)2(optional)?";

    // Require explicit field labels or IDs; never guess field order on a financial form.
    static AccessibilityNodeInfo field(List<AccessibilityNodeInfo> nodes, String name) {
        AccessibilityNodeInfo match = null;
        for (AccessibilityNodeInfo n : nodes) {
            if (!n.isEditable() || !n.isVisibleToUser() || !n.isEnabled()) continue;
            // ShopeePay drops the hint once filled and shows the name as a separate label beside the field.
            boolean fits = named(n.getHintText(), name) || named(n.getText(), name)
                    || named(n.getContentDescription(), name) || named(n.getViewIdResourceName(), name)
                    || n.getLabeledBy() != null && named(n.getLabeledBy().getText(), name);
            AccessibilityNodeInfo parent = n.getParent();
            for (int i = 0; parent != null && i < parent.getChildCount(); i++) {
                AccessibilityNodeInfo sibling = parent.getChild(i);
                if (sibling != null && !sibling.isEditable() && named(sibling.getText(), name)) fits = true;
            }
            if (fits) {
                if (match != null) return null; // ambiguous: leave it for the user
                match = n;
            }
        }
        return match;
    }

    static String normalize(CharSequence value) {
        return value == null ? "" : value.toString().replace('\u00a0', ' ').trim().toLowerCase(Locale.US);
    }

    static boolean selectedBiller(AccessibilityNodeInfo field, String code) {
        return normalize(field.getText()).matches(java.util.regex.Pattern.quote(code) + "\\s*[-–]\\s*\\S.*");
    }

    private static boolean named(CharSequence label, String name) {
        String s = normalize(label);
        s = s.substring(s.lastIndexOf('/') + 1).replaceAll("[^a-z0-9]", "");
        return s.matches(name);
    }

    static boolean fill(AccessibilityNodeInfo n, String value) {
        if (n.getText() != null && value.contentEquals(n.getText())) return true;
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
        return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }
}
