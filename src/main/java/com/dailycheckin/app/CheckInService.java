package com.dailycheckin.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Prompts at the chosen time (default 9:00), and runs only after Proceed. If locked or an app failed,
 * it tries again on the next unlock. At most MAX_ATTEMPTS automatic runs a day, so a broken app
 * doesn't take over the phone on every unlock.
 * For each app: launch it, keep tapping the deepest step whose screen is showing,
 * stop when the check-in screen shows the task's done text.
 */
public class CheckInService extends AccessibilityService {
    private static final long TIMEOUT_MS = 120_000; // Starbucks day-7 special check-in loads slowly
    private static final long AUTH_TIMEOUT_MS = 180_000;
    private static final long TICK_MS = 1_500;
    /** Labels of popup close buttons (whole label, lower-cased). */
    private static final String CLOSE = "(close|close button|closed|dismiss|skip|not now|later|maybe later|no thanks|✕|×|x)";
    private static final int MAX_ATTEMPTS = 4; // first run + 3 unlock retries

    /**
     * steps: {screen marker (null = any screen), text to tap}, deepest step last.
     * done: text that means checked in, trusted only on the last step's screen. Texts are lower-cased.
     */
    static final class Task {
        final String name, pkg, done;
        final String[][] steps;
        Task(String name, String pkg, String done, String[]... steps) {
            this.name = name; this.pkg = pkg; this.done = done; this.steps = steps;
        }
    }

    static final Task[] TASKS = {
        // after check-in: "you got 1 coins!" popup, then the button becomes "earn extra N coins today"
        new Task("Shopee", "com.shopee.my", "(?s).*(you got|earn extra|tomorrow|come back|checked in).*",
                new String[]{null, "home"},
                new String[]{null, "wallet_bar_cell_coin"},
                // wording changes ("check-in today to get 1 coins" -> "check in to get rewards", 13 Oct); the id doesn't
                new String[]{"coins reward page", "(?s)(id:buttoncheckin|check.?in (today|to get).*)"}),
        // day 7: button "check-in today to unlock your mystery gift" -> "lucky guess" box screen -> "you've won / 50 stars"
        new Task("Starbucks", "com.starbucks.malaysia", "(?s).*(tomorrow|you.ve won).*",
                new String[]{null, "home"},
                new String[]{null, "check-in"},
                new String[]{"tap to open the mystery box.", "tap to open the mystery box."},
                new String[]{"daily check-in", "(?s)(?!daily check-in$).*(check.?in|claim|collect).*"}),
        // last: asks for a fingerprint on every launch (payment app lock - left on)
        new Task("ShopeePay", "com.shopeepay.my", "(?s).*(check-in completed|you have received|tomorrow).*",
                new String[]{null, "home"},
                new String[]{null, "free coins daily"},
                new String[]{"shopeepay daily check-in", "(?s)check-in to get.*"}),
    };

    static CheckInService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Task> queue = new ArrayList<>();
    private final StringBuilder results = new StringBuilder();
    private Task current;
    private long lastClick;
    private int taps, closes;
    private String lastMethod = "";
    private boolean waitingForAuth;
    private String historyId;
    static String activeHistoryId() { return instance == null ? "" : instance.historyId; }
    private final Runnable timeout = () -> taskDone(waitingForAuth ? "auth_timeout" : "timeout");
    private boolean billFormSeen, billChecked;
    private int billSlot;
    private String billerValue, ref1Value, ref2Value;
    private final BroadcastReceiver unlock = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (isDue(c)) prompt();
            else sleepIfIdle(); // waited past midnight: nothing due until run time, don't sit switched on
        }
    };

    @Override protected void onServiceConnected() {
        instance = this;
        schedule(this);
        IntentFilter back = new IntentFilter(Intent.ACTION_USER_PRESENT);
        back.addAction(Intent.ACTION_SCREEN_ON); // no lock screen: no USER_PRESENT; with one, start() waits for the unlock
        registerReceiver(unlock, back);
        long approvedAt = prefs(this).getLong("run_approved_at", 0);
        prefs(this).edit().remove("run_approved_at").apply();
        if (RunApproval.fresh(approvedAt, System.currentTimeMillis()) && ready(this) && !locked(this)) {
            start(false);
        } else if (prefs(this).contains("bill_run_slot")) {
            int slot = prefs(this).getInt("bill_run_slot", 0);
            prefs(this).edit().remove("bill_run_slot").apply();
            startBill(slot);
        } else if (prefs(this).getBoolean("run_now", false)) { // "Check in now" switched us on
            prefs(this).edit().remove("run_now").apply();
            start(true);
        } else if (isDue(this)) {
            prompt(); // if the phone is locked this waits for the unlock broadcast
        }
        sleepIfIdle();
    }

    // ---- accessibility on only while needed: bank apps refuse to open while it's on ----

    /** Granted once over adb: pm grant <this package> android.permission.WRITE_SECURE_SETTINGS */
    static boolean canControl(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    /** Switch this service on (system then binds it -> onServiceConnected). False if not permitted. */
    static boolean enable(Context c) {
        if (!canControl(c)) return false;
        android.content.ContentResolver cr = c.getContentResolver();
        android.content.ComponentName me = new android.content.ComponentName(c, CheckInService.class);
        String cur = android.provider.Settings.Secure.getString(cr, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        StringBuilder list = new StringBuilder(me.flattenToString());
        if (cur != null) {
            for (String s : cur.split(":")) {
                if (!s.isEmpty() && !me.equals(android.content.ComponentName.unflattenFromString(s))) list.append(':').append(s);
            }
        }
        android.provider.Settings.Secure.putString(cr, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list.toString());
        android.provider.Settings.Secure.putInt(cr, android.provider.Settings.Secure.ACCESSIBILITY_ENABLED, 1);
        return true;
    }

    /**
     * Turn ourselves off unless we're running, or waiting behind the lock screen for the unlock.
     * A retry still owed while the phone is in use is left to the retry alarm: staying on until the
     * next unlock got bank apps flagged after a failed run. Only if we can turn back on.
     */
    void sleepIfIdle() {
        if (current != null || !queue.isEmpty() || !canControl(this)) return;
        boolean due = isDue(this);
        if (due && locked(this)) return;
        if (due) retryLater(this);
        disableSelf();
    }

    /** Not in use: locked, or screen off (a phone with no lock screen is never "locked"). */
    static boolean locked(Context c) {
        return c.getSystemService(KeyguardManager.class).isKeyguardLocked()
                || !c.getSystemService(android.os.PowerManager.class).isInteractive();
    }

    /** Look again in 15 min: Alarm switches us on only once the phone is locked, to run on the next unlock. */
    static void retryLater(Context c) { retryLater(c, 15); }

    static void retryLater(Context c, int minutes) {
        boolean reminder = minutes == 60;
        PendingIntent pi = PendingIntent.getBroadcast(c, reminder ? 2 : 1,
                new Intent(c, Alarm.class).setAction(reminder ? "remind" : "retry"), PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + minutes * 60_000L, pi);
    }

    @Override public boolean onUnbind(Intent intent) {
        handler.removeCallbacksAndMessages(null);
        RunHistory.update(this, historyId, "interrupted");
        historyId = null;
        instance = null;
        unregisterReceiver(unlock);
        return super.onUnbind(intent);
    }

    @Override public void onInterrupt() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("checkin", MODE_PRIVATE);
    }

    static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    static boolean doneToday(Context c, Task t) {
        return today().equals(prefs(c).getString("done_" + t.pkg, ""));
    }

    /** Daily run time in minutes after midnight. */
    static int runMinutes(Context c) {
        return prefs(c).getInt("run_minutes", 9 * 60);
    }

    static String runTime(Context c) {
        int m = runMinutes(c);
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    private int attemptsToday() { return attemptsToday(this); }

    private static int attemptsToday(Context c) {
        SharedPreferences p = prefs(c);
        return today().equals(p.getString("attempts_date", "")) ? p.getInt("attempts", 0) : 0;
    }

    /** Per-app switch in the app screen; on by default. */
    static boolean isOn(Context c, Task t) {
        return prefs(c).getBoolean("on_" + t.pkg, true);
    }

    private boolean anyUndone() { return anyUndone(this); }

    private static boolean anyUndone(Context c) {
        if (MonthlyBill.due(c)) return true;
        for (Task t : TASKS) if (isOn(c, t) && !doneToday(c, t)) return true;
        return false;
    }

    static boolean isDue(Context c) {
        return ready(c) && !hasPendingPrompt(c);
    }

    private static boolean ready(Context c) {
        Calendar now = Calendar.getInstance();
        int nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        return nowMinutes >= runMinutes(c) && attemptsToday(c) < MAX_ATTEMPTS && anyUndone(c)
                && System.currentTimeMillis() >= prefs(c).getLong("snooze_until", 0);
    }

    private static boolean hasPendingPrompt(Context c) {
        return RunApproval.pending(today(), prefs(c).getString("prompt_date", ""), prefs(c).getString("prompt_id", ""));
    }

    private static void clearPrompt(Context c) {
        prefs(c).edit().remove("prompt_date").remove("prompt_id").apply();
        c.getSystemService(NotificationManager.class).cancel(2);
    }

    /** Approval comes only from the explicit Proceed action; no countdown starts a run. */
    static boolean approve(Context c, String suppliedId) {
        boolean matches = RunApproval.matches(today(), prefs(c).getString("prompt_date", ""),
                prefs(c).getString("prompt_id", ""), suppliedId);
        if (!matches) return false;
        clearPrompt(c); // consume once, including an expired or locked-device attempt
        if (!ready(c) || locked(c)) {
            if (instance != null) instance.sleepIfIdle();
            return false;
        }
        if (instance != null && !instance.busy()) {
            instance.start(false);
            return true;
        }
        if (instance != null) return false;
        prefs(c).edit().putLong("run_approved_at", System.currentTimeMillis()).apply();
        if (enable(c)) return true;
        prefs(c).edit().remove("run_approved_at").apply();
        return false;
    }

    /** Wait for the user's Proceed / Later choice, with accessibility off when idle. */
    void prompt() {
        if (current != null || !queue.isEmpty() || hasPendingPrompt(this) || locked(this)) return;
        String id = java.util.UUID.randomUUID().toString();
        prefs(this).edit().putString("prompt_date", today()).putString("prompt_id", id).apply();
        Intent approve = new Intent(this, MainActivity.class).setAction("daily_checkin_proceed")
                .putExtra("prompt_id", id).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent proceed = PendingIntent.getActivity(this, 20, approve,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent open = PendingIntent.getActivity(this, 21, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification.Action.Builder proceedAction = new Notification.Action.Builder(null, "Proceed", proceed);
        if (Build.VERSION.SDK_INT >= 31) proceedAction.setAuthenticationRequired(true);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("prompt", "Check-in prompt", NotificationManager.IMPORTANCE_HIGH));
        nm.notify(2, new Notification.Builder(this, "prompt")
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(MonthlyBill.due(this) ? "Proceed with check-ins and bill preparation?" : "Proceed with daily check-ins?")
                .setContentText("Tap Proceed to start. Nothing starts until you choose.")
                .setContentIntent(open)
                .setDeleteIntent(action("later")) // swiped away: ask again in an hour, don't lose the day
                .addAction(proceedAction.build())
                .addAction(new Notification.Action.Builder(null, "Later (1h)", action("later")).build())
                .build());
        sleepIfIdle();
    }

    private PendingIntent action(String a) {
        return PendingIntent.getBroadcast(this, a.hashCode(), new Intent(this, Alarm.class).setAction(a), PendingIntent.FLAG_IMMUTABLE);
    }

    /** Later postpones the next explicit Proceed prompt by one hour. */
    static void answer(Context c, String a) {
        if (!"later".equals(a) || !hasPendingPrompt(c)) return;
        clearPrompt(c);
        prefs(c).edit().remove("run_approved_at").apply();
        prefs(c).edit().putLong("snooze_until", System.currentTimeMillis() + 60 * 60_000L).apply();
        if (canControl(c)) retryLater(c, 60);
        if (instance != null) instance.sleepIfIdle();
    }

    /** all = the "Check in now" button: also redo apps already checked in, and don't count as an attempt. */
    void start(boolean all) {
        if (current != null || !queue.isEmpty()) return;
        // locked phone: wait for the unlock broadcast instead
        if (locked(this)) return;
        clearPrompt(this);
        if (!all) {
            prefs(this).edit().putString("attempts_date", today()).putInt("attempts", attemptsToday() + 1).apply();
        }
        for (Task t : TASKS) if (isOn(this, t) && (all || !doneToday(this, t))) queue.add(t);
        if (!all && MonthlyBill.due(this)) { billSlot = MonthlyBill.next(this, -1); queue.add(MonthlyBill.TASK); }
        results.setLength(0);
        next();
    }

    boolean busy() { return current != null || !queue.isEmpty(); }

    /** Prepare one bill now, switching ourselves on if needed. False = busy or not permitted. */
    static boolean prepare(Context c, int slot) {
        if (slot < 0 || slot >= MonthlyBill.BILLS || !MonthlyBill.configured(c, slot) || !MonthlyBill.isOn(c, slot)) return false;
        if (instance != null) {
            if (instance.busy()) return false;
            instance.startBill(slot);
            return true;
        }
        prefs(c).edit().putInt("bill_run_slot", slot).commit();
        if (enable(c)) return true;
        prefs(c).edit().remove("bill_run_slot").apply();
        return false;
    }

    void startBill(int slot) {
        if (busy() || locked(this) || !MonthlyBill.configured(this, slot) || !MonthlyBill.isOn(this, slot)) return;
        clearPrompt(this);
        if (Build.VERSION.SDK_INT >= 31) performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE); // started from "I've paid"
        billSlot = slot;
        results.setLength(0);
        queue.add(MonthlyBill.TASK);
        next();
    }

    private void next() {
        if (queue.isEmpty()) {
            current = null;
            String summary = results.toString().trim();
            notifyResult(summary, anyUndone() && attemptsToday() < MAX_ATTEMPTS);
            performGlobalAction(GLOBAL_ACTION_HOME);
            sleepIfIdle();
            return;
        }
        current = queue.remove(0);
        if (current == MonthlyBill.TASK) {
            // A bill may have been paused while daily check-ins were running.
            if (!MonthlyBill.isOn(this, billSlot)) {
                billSlot = MonthlyBill.next(this, -1);
                if (billSlot < 0) { current = null; next(); return; }
            }
            billFormSeen = false;
            billChecked = false;
            billerValue = MonthlyBill.value(this, billSlot, "biller");
            ref1Value = MonthlyBill.value(this, billSlot, "ref1");
            ref2Value = MonthlyBill.value(this, billSlot, "ref2");
            prefs(this).edit().putString("bill_attempt_month", MonthlyBill.month())
                    .putString("bill_" + MonthlyBill.key(billSlot, "status"), "Preparing in ShopeePay; payment is not confirmed.").apply();
        }
        historyId = RunHistory.begin(this, current == MonthlyBill.TASK
                ? RunHistory.billTask(this, billSlot) : RunHistory.dailyTask(current.pkg));
        waitingForAuth = false;
        taps = 0;
        closes = 0;
        lastMethod = "";
        Intent launch = getPackageManager().getLaunchIntentForPackage(current.pkg);
        if (launch == null) { taskDone("missing"); return; }
        // fresh start so the app opens on its home screen, not wherever it was left
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(launch);
        handler.postDelayed(timeout, TIMEOUT_MS);
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, TICK_MS);
    }

    /**
     * Re-check the screen on a timer, not only on accessibility events: a tap that lands before
     * the button is ready changes nothing, so no new event arrives and we'd never tap again
     * (Starbucks failed this way on 5 Oct).
     */
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (current == null) return;
            if (locked(CheckInService.this)) { stopForLock(); return; }
            check();
            if (current != null) handler.postDelayed(this, TICK_MS);
        }
    };

    /** Phone locked mid-run: drop it quietly (no "Failed"), finish at the next unlock. */
    private void stopForLock() {
        if (current == MonthlyBill.TASK) {
            finishBill("locked");
            return;
        }
        handler.removeCallbacks(timeout);
        RunHistory.update(this, historyId, "locked");
        historyId = null;
        handler.removeCallbacks(tick);
        queue.clear();
        current = null;
        sleepIfIdle(); // due + locked: stays on for the unlock broadcast
    }

    private void taskDone(String result) {
        handler.removeCallbacks(timeout);
        if (current == null) return;
        if (current == MonthlyBill.TASK) {
            finishBill(result);
            return;
        }
        RunHistory.update(this, historyId, result);
        historyId = null;
        if (result.equals("done")) {
            // method = how the final press was made, kept for debugging
            prefs(this).edit().putString("done_" + current.pkg, today()).putString("method_" + current.pkg, lastMethod).apply();
        }
        results.append(current.name).append(": ").append((HistoryEntry.needsAttention(result) ? "Failed: " : "") + HistoryEntry.title(result)).append('\n');
        next();
    }

    private void finishBill(String outcome) {
        String status = HistoryEntry.detail(outcome);
        RunHistory.update(this, historyId, outcome);
        historyId = null;
        handler.removeCallbacks(timeout);
        handler.removeCallbacks(tick);
        current = null;
        queue.clear();
        prefs(this).edit().putString("bill_" + MonthlyBill.key(billSlot, "status"), status)
                .putLong("snooze_until", System.currentTimeMillis() + 60 * 60_000L).apply();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.cancel(2);
        nm.createNotificationChannel(new NotificationChannel("bills", "Monthly bills", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(this, 3, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder note = new Notification.Builder(this, "bills").setSmallIcon(R.drawable.ic_notify)
                .setContentTitle("Bill " + billerValue + ": your action needed").setContentText(status)
                .setStyle(new Notification.BigTextStyle().bigText(status)).setContentIntent(open).setAutoCancel(true);
        if (billChecked) {
            // The app can't see whether a payment went through, so the user says so. This starts the next bill.
            Intent paid = new Intent(this, Alarm.class).setAction("bill_paid").putExtra("slot", billSlot).putExtra("month", MonthlyBill.month());
            Notification.Action.Builder done = new Notification.Action.Builder(null, "I've paid",
                    PendingIntent.getBroadcast(this, 4, paid, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            if (Build.VERSION.SDK_INT >= 31) done.setAuthenticationRequired(true);
            note.addAction(done.build());
        }
        nm.notify(3, note.build());
        // Leave ShopeePay on screen and release accessibility before the user pays.
        disableSelf();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        check();
    }

    /** Look at the screen: done? waiting for a fingerprint? otherwise tap the deepest step showing. */
    private void check() {
        if (current == null) return;
        if (locked(this)) { stopForLock(); return; }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        List<AccessibilityNodeInfo> nodes = new ArrayList<>();
        collect(root, nodes);

        // app lock (system prompt, or the app's own like ShopeePay's): the user must touch the sensor,
        // so give them time and don't tap anything meanwhile
        for (AccessibilityNodeInfo n : nodes) {
            String t = text(n);
            if (t.equals("authentication required") || t.contains("fingerprint sensor")) {
                if (!waitingForAuth) {
                    waitingForAuth = true;
                    RunHistory.update(this, historyId, "auth");
                    handler.removeCallbacks(timeout);
                    handler.postDelayed(timeout, AUTH_TIMEOUT_MS);
                }
                return;
            }
        }
        if (!current.pkg.contentEquals(root.getPackageName())) return;
        if (waitingForAuth) {
            waitingForAuth = false;
            RunHistory.update(this, historyId, "running");
            handler.removeCallbacks(timeout);
            handler.postDelayed(timeout, TIMEOUT_MS);
        }
        if (current == MonthlyBill.TASK) { prepareBill(nodes); return; }
        List<String> texts = new ArrayList<>();
        for (AccessibilityNodeInfo n : nodes) texts.add(text(n));

        // only trust the done text on the check-in screen itself, not in some home-page banner
        String[] last = current.steps[current.steps.length - 1];
        // except a prize popup ("you've won", Starbucks day 7), which never shows the check-in screen's title
        boolean onLast = texts.contains(last[0]);
        for (String t : texts) {
            if (t.matches(current.done) && (onLast || t.matches("you.ve won"))) { taskDone("done"); return; }
        }

        if (SystemClock.uptimeMillis() - lastClick < 2000) return; // let the last tap land

        if (closePopup(nodes)) return;

        for (int s = current.steps.length - 1; s >= 0; s--) {
            String marker = current.steps[s][0], target = current.steps[s][1];
            if (marker != null && !texts.contains(marker)) continue;
            for (int i = 0; i < nodes.size(); i++) {
                if (texts.get(i).matches(target) || idKey(nodes.get(i)).matches(target)) { tap(nodes.get(i)); return; }
            }
        }
    }

    /**
     * Promo popups (ShopeePay shows one most days): close them first. The button underneath can
     * still be in the tree, so tapping it would just hit the popup.
     * Capped, so a "close" label that never goes away can't stall the run.
     */
    private boolean closePopup(List<AccessibilityNodeInfo> nodes) {
        for (AccessibilityNodeInfo n : nodes) {
            if (closes >= 3) break;
            String id = n.getViewIdResourceName();
            if (text(n).matches(CLOSE) || (id != null && id.toLowerCase(Locale.US).matches(".*(close|dismiss).*"))) {
                closes++;
                tap(n);
                return true;
            }
        }
        return false;
    }

    private void prepareBill(List<AccessibilityNodeInfo> nodes) {
        // Check Bill is pressed once, and nothing after it: whatever comes next is the user's.
        if (billChecked) {
            long waited = SystemClock.uptimeMillis() - lastClick;
            if (waited < 2000) return; // let the tap land before switching off
            boolean still = false;
            for (AccessibilityNodeInfo n : nodes) if (n.isVisibleToUser() && text(n).equals("check bill")) still = true;
            if (!still) finishBill("bill_ready");
            else if (waited > 15_000) finishBill("bill_error");
            return;
        }
        AccessibilityNodeInfo biller = MonthlyBill.field(nodes, MonthlyBill.BILLER), ref = MonthlyBill.field(nodes, MonthlyBill.REF1);
        if (biller != null || ref != null) billFormSeen = true;
        if (biller != null) {
            boolean selected = MonthlyBill.selectedBiller(biller, billerValue);
            AccessibilityNodeInfo ref2 = ref2Value.isEmpty() ? null : MonthlyBill.field(nodes, MonthlyBill.REF2);
            boolean ref1Done = ref != null && ref1Value.contentEquals(ref.getText() == null ? "" : ref.getText());
            boolean ref2Done = ref2Value.isEmpty() || ref2 != null && ref2Value.contentEquals(ref2.getText() == null ? "" : ref2.getText());
            if (selected && ref1Done && ref2Done) {
                if (SystemClock.uptimeMillis() - lastClick < 2000) return; // let the form accept Ref-1
                AccessibilityNodeInfo button = null;
                for (AccessibilityNodeInfo n : nodes) {
                    if (!n.isVisibleToUser() || !n.isEnabled() || !text(n).equals("check bill")) continue;
                    if (button != null) return; // ambiguous: leave it for the user
                    button = n;
                }
                if (button != null) { billChecked = true; tap(button); }
                return;
            }
            if (SystemClock.uptimeMillis() - lastClick < 2000) return;
            if (!selected && MonthlyBill.normalize(biller.getText()).equals(billerValue)) {
                // Search results include similar prefixes. Select the exact code only.
                boolean search = false;
                for (AccessibilityNodeInfo n : nodes) if (text(n).equals("search result")) search = true;
                if (!search) return;
                AccessibilityNodeInfo exact = null;
                for (AccessibilityNodeInfo n : nodes) {
                    if (!n.isEditable() && n.isVisibleToUser() && text(n).equals(billerValue)) {
                        if (exact != null) return;
                        exact = n;
                    }
                }
                if (exact != null) tap(exact);
                return;
            }
            lastClick = SystemClock.uptimeMillis();
            boolean filled = selected && ref1Done ? ref2 == null || MonthlyBill.fill(ref2, ref2Value) : selected ? ref == null || MonthlyBill.fill(ref, ref1Value) : MonthlyBill.fill(biller, billerValue);
            if (!filled) {
                finishBill("fill_failed");
            }
            return;
        }
        if (billFormSeen) return;
        // If a form is already showing, do not navigate or press anything on it.
        for (AccessibilityNodeInfo n : nodes) if (n.isEditable() && n.isVisibleToUser()) return;
        if (SystemClock.uptimeMillis() - lastClick < 2000) return;
        if (closePopup(nodes)) return;
        for (String target : new String[]{"jompay", "bill payment", "bill payments", "pay bills", "bills"}) {
            for (AccessibilityNodeInfo n : nodes) {
                if (n.isVisibleToUser() && n.isEnabled() && text(n).equals(target)) { tap(n); return; }
            }
        }
    }

    private static void collect(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> out) {
        if (n == null) return;
        out.add(n);
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), out);
    }

    /** "id:<view id>" (lower-cased, package prefix dropped) so steps can match a button by id; "" if none. */
    private static String idKey(AccessibilityNodeInfo n) {
        String id = n.getViewIdResourceName();
        if (id == null) return "";
        return "id:" + id.substring(id.indexOf('/') + 1).toLowerCase(Locale.US);
    }

    private static String text(AccessibilityNodeInfo n) {
        // text can be "" with the label in the description (Starbucks' button on 4 Oct), so fall back on empty too
        CharSequence t = n.getText();
        if (t == null || t.length() == 0) t = n.getContentDescription();
        return t == null ? "" : t.toString().trim().toLowerCase(Locale.US);
    }

    /** Real tap on the centre of the node: works whether or not the app marks it clickable. */
    /**
     * Alternate two ways of pressing, since apps differ: an accessibility click (Starbucks' check-in
     * button ignores fake finger taps, 5 Oct) and a finger tap (Shopee's button isn't marked clickable).
     */
    private void tap(AccessibilityNodeInfo n) {
        lastClick = SystemClock.uptimeMillis();
        if (taps++ % 2 == 0 && n.isClickable() && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            lastMethod = "click";
            return;
        }
        lastMethod = "tap";
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        Path p = new Path();
        p.moveTo(r.centerX(), r.centerY());
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 50)).build(), null, null);
    }

    private void notifyResult(String summary, boolean retry) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("results", "Check-in results", NotificationManager.IMPORTANCE_DEFAULT));
        // short form for the notification; the full text (with last screen) stays in the app
        String text = summary.replaceAll("Failed[^\n]*", "Failed") + (retry ? "\nWill try again at a later unlock" : "");
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, new Notification.Builder(this, "results")
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(summary.contains("Failed") ? "Check-in failed" : "Checked in")
                .setContentText(text.replace('\n', ' '))
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }

    /** Next daily run. Called on connect, after each daily alarm, and when the time is changed. */
    static void schedule(Context c) {
        int m = runMinutes(c);
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, m / 60);
        t.set(Calendar.MINUTE, m % 60);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (!t.after(Calendar.getInstance())) t.add(Calendar.DAY_OF_MONTH, 1);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, new Intent(c, Alarm.class), PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
        }
    }

    public static class Alarm extends BroadcastReceiver {
        /** Daily alarm, or boot / app update (alarms are wiped on reboot, and the service may be off to re-set them). */
        @Override public void onReceive(Context c, Intent i) {
            if ("later".equals(i.getAction())) { answer(c, i.getAction()); return; }
            if ("bill_paid".equals(i.getAction())) {
                c.getSystemService(NotificationManager.class).cancel(3);
                MonthlyBill.paid(c, i.getIntExtra("slot", 0), i.getStringExtra("month"));
                return;
            }
            boolean restarted = Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())
                    || Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction());
            if (restarted) { // the prompt and the Later alarm are gone: forget both so today is asked again
                clearPrompt(c);
                prefs(c).edit().remove("snooze_until").apply();
            }
            boolean retry = "retry".equals(i.getAction());
            boolean reminder = "remind".equals(i.getAction());
            if (!retry && !reminder) schedule(c);
            if (!isDue(c)) return;
            if (restarted) { if (canControl(c)) retryLater(c); return; } // retry alarm was wiped too
            if (instance != null) {
                instance.prompt();
            } else if (retry && !locked(c)) {
                retryLater(c); // phone in use: don't interrupt, and don't sit switched on
            } else {
                enable(c); // onServiceConnected takes it from there
            }
        }
    }
}
