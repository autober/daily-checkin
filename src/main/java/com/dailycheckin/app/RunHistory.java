package com.dailycheckin.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

final class RunHistory {
    private static final String KEY = "history_v1_entries";

    static String dailyTask(String pkg) {
        if (pkg.equals("com.shopee.my")) return "daily_shopee";
        if (pkg.equals("com.starbucks.malaysia")) return "daily_starbucks";
        if (pkg.equals("com.shopeepay.my")) return "daily_shopeepay";
        throw new IllegalArgumentException("Unsupported history task");
    }

    static String billTask(Context c, int slot) {
        String code = MonthlyBill.value(c, slot, "biller");
        if (code.equals("5454")) return "bill_tnb";
        if (code.equals("8888")) return "bill_unifi";
        if (code.equals("68502")) return "bill_water";
        return "bill_" + (slot + 1);
    }

    static synchronized List<HistoryEntry> read(Context c) {
        // Older last-run values could contain raw screen text. Do not migrate or display them.
        if (CheckInService.prefs(c).contains("last")) CheckInService.prefs(c).edit().remove("last").apply();
        List<HistoryEntry> entries = new ArrayList<>();
        int oldCount = 0;
        try {
            JSONArray array = new JSONArray(CheckInService.prefs(c).getString(KEY, "[]"));
            oldCount = array.length();
            long now = System.currentTimeMillis();
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id"), task = o.optString("task"), outcome = o.optString("outcome");
                long started = o.optLong("started"), updated = o.optLong("updated");
                if (!id.matches("[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}") || !HistoryEntry.validTask(task)
                        || !HistoryEntry.validOutcome(outcome) || !HistoryEntry.retained(started, now)
                        || updated < started || updated > now) continue;
                entries.add(new HistoryEntry(id, task, outcome, started, updated));
            }
        } catch (JSONException invalid) { oldCount = -1; }
        Collections.sort(entries, (a, b) -> Long.compare(b.started, a.started));
        if (entries.size() > HistoryEntry.LIMIT) entries = new ArrayList<>(entries.subList(0, HistoryEntry.LIMIT));
        if (entries.size() != oldCount) save(c, entries);
        return entries;
    }

    static synchronized String begin(Context c, String task) {
        if (!HistoryEntry.validTask(task)) throw new IllegalArgumentException("Unsupported history task");
        List<HistoryEntry> entries = read(c);
        String id = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        entries.add(0, new HistoryEntry(id, task, "running", now, now));
        while (entries.size() > HistoryEntry.LIMIT) entries.remove(entries.size() - 1);
        save(c, entries);
        return id;
    }

    static synchronized void update(Context c, String id, String outcome) {
        if (id == null || !HistoryEntry.validOutcome(outcome)) return;
        List<HistoryEntry> entries = read(c);
        for (int i = 0; i < entries.size(); i++) {
            HistoryEntry e = entries.get(i);
            if (e.id.equals(id)) {
                entries.set(i, new HistoryEntry(e.id, e.task, outcome, e.started, Math.max(e.started, System.currentTimeMillis())));
                save(c, entries);
                return;
            }
        }
    }

    private static void save(Context c, List<HistoryEntry> entries) {
        JSONArray array = new JSONArray();
        try {
            for (HistoryEntry e : entries) {
                JSONObject o = new JSONObject();
                o.put("id", e.id).put("task", e.task).put("outcome", e.outcome)
                        .put("started", e.started).put("updated", e.updated);
                array.put(o);
            }
        } catch (JSONException impossible) { throw new IllegalStateException("Cannot save history", impossible); }
        CheckInService.prefs(c).edit().putString(KEY, array.toString()).apply();
    }
}
