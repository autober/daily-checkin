package com.dailycheckin.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.List;

/** Built in code (no layout XML / libraries); rebuilt on every resume so it always shows fresh state. */
public class MainActivity extends Activity {
    private static final int BROWN = 0xFF193D34, GOLD = 0xFFA9D6B5;
    private int GREEN, RED, BG, CARD, TEXT, GREY, AMBER_BG, SOFT, SELECTED, SECONDARY, ACTION;
    private boolean dark;

    private int insetTop, insetBottom;
    private int selectedTab = 0;

    @Override protected void onCreate(Bundle b) {
        dark = CheckInService.prefs(this).getBoolean("dark_theme", false);
        setTheme(dark ? R.style.AppDark : R.style.AppLight);
        applyPalette();
        super.onCreate(b);
        if (b != null) selectedTab = Math.max(0, Math.min(1, b.getInt("selected_tab", 0)));
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 0);
        render(); // creates the window's decor view, needed before touching insets below
        // Edge-to-edge: match system-bar icon contrast to the app's chosen theme.
        if (Build.VERSION.SDK_INT >= 30) getWindow().getInsetsController().setSystemBarsAppearance(dark ? 0 : 0x18, 0x18);
        else getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(CARD);
        getWindow().getDecorView().setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            if (top != insetTop || bottom != insetBottom) { // re-rendering re-dispatches insets; avoid a loop
                insetTop = top;
                insetBottom = bottom;
                render();
            }
            return insets;
        });
        handleProceed(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleProceed(intent);
    }

    private void handleProceed(Intent intent) {
        if (!"daily_checkin_proceed".equals(intent.getAction())) return;
        intent.setAction(null);
        boolean started = CheckInService.approve(this, intent.getStringExtra("prompt_id"));
        if (!started) android.widget.Toast.makeText(this,
                "This prompt is no longer ready. Check setup and use Check in now.", android.widget.Toast.LENGTH_LONG).show();
    }

    private void applyPalette() {
        GREEN = dark ? 0xFFA8DDBA : 0xFF146B50;
        RED = dark ? 0xFFFFAEA3 : 0xFFB13D35;
        BG = dark ? 0xFF111A16 : 0xFFF4F6F2;
        CARD = dark ? 0xFF1D2922 : Color.WHITE;
        TEXT = dark ? 0xFFE7EEE8 : 0xFF20372F;
        GREY = dark ? 0xFFA7B5AB : 0xFF617168;
        AMBER_BG = dark ? 0xFF3A3020 : 0xFFFFF1D9;
        SOFT = dark ? 0xFF26392C : 0xFFE8EFE8;
        SELECTED = dark ? 0xFF304A38 : 0xFFE3EEE5;
        SECONDARY = dark ? 0xFF293C30 : 0xFFEDF3ED;
        ACTION = dark ? 0xFF27674D : 0xFF146B50;
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("selected_tab", selectedTab);
        super.onSaveInstanceState(state);
    }

    private void render() {
        LinearLayout shell = vertical();
        shell.setBackgroundColor(BG);
        shell.addView(header());
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = vertical();
        body.setPadding(dp(20), dp(8), dp(20), dp(16));
        boolean on = CheckInService.instance != null, auto = CheckInService.canControl(this);
        if (auto) CheckInService.schedule(this);
        if (selectedTab == 0) {
            if (!auto && !on) body.addView(setupNotice());
            body.addView(dailySummary(on || auto));
            body.addView(todayCard());
            body.addView(activityLink());
            body.addView(helpCard());
        } else {
            if (!on && !auto) body.addView(setupNotice());
            body.addView(monthlyBillCard(on || auto));
        }
        scroll.addView(body);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        shell.addView(navigation());
        setContentView(shell);
    }

    private View header() {
        LinearLayout h = vertical();
        h.setPadding(dp(24), insetTop + dp(8), dp(24), dp(6));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        logo.setContentDescription("Daily Check-In robot logo");
        LinearLayout.LayoutParams logoSize = new LinearLayout.LayoutParams(dp(32), dp(32));
        logoSize.setMargins(0, 0, dp(10), 0);
        top.addView(logo, logoSize);
        top.addView(text("DAILY CHECK-IN", 11, GREEN, true), new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(text(new SimpleDateFormat("EEE, d MMM", Locale.US).format(new Date()), 12, GREY, false));
        ImageView theme = new ImageView(this);
        theme.setImageResource(dark ? R.drawable.ic_theme_sun : R.drawable.ic_theme_moon);
        theme.setImageTintList(ColorStateList.valueOf(GREEN));
        theme.setPadding(dp(12), dp(12), dp(12), dp(12));
        theme.setContentDescription(dark ? "Switch to light theme" : "Switch to dark theme");
        theme.setTooltipText(dark ? "Light theme" : "Dark theme");
        theme.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33146B50), null, rounded(CARD, 12)));
        theme.setOnClickListener(v -> {
            CheckInService.prefs(this).edit().putBoolean("dark_theme", !dark).apply();
            recreate();
        });
        top.addView(theme, new LinearLayout.LayoutParams(dp(48), dp(48)));
        h.addView(top);
        TextView title = text(new String[]{"A little, every day.", "Monthly bills"}[selectedTab], 28, TEXT, true);
        title.setPadding(0, dp(2), 0, 0);
        h.addView(title);
        return h;
    }

    private View navigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setBackgroundColor(CARD);
        nav.setPadding(dp(16), dp(10), dp(16), dp(10) + insetBottom);
        String[] names = {"Daily", "Bills"};
        for (int i = 0; i < names.length; i++) {
            final int tab = i;
            TextView item = text(names[i], 15, selectedTab == i ? GREEN : GREY, selectedTab == i);
            item.setGravity(Gravity.CENTER);
            item.setMinHeight(dp(48));
            item.setSelected(selectedTab == i);
            item.setContentDescription(names[i] + (selectedTab == i ? ", selected tab" : ", tab"));
            item.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33146B50), rounded(selectedTab == i ? SELECTED : CARD, 14), null));
            item.setOnClickListener(v -> { selectedTab = tab; render(); });
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return nav;
    }

    private View setupNotice() {
        TextView notice = text("Finish setup to enable automatic check-ins", 14, GREEN, true);
        notice.setPadding(dp(14), dp(12), dp(14), dp(12));
        notice.setMinHeight(dp(48));
        notice.setBackground(rounded(AMBER_BG, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(12));
        notice.setLayoutParams(lp);
        notice.setOnClickListener(v -> {
            LinearLayout content = vertical();
            content.addView(setupCard());
            content.addView(accessibilityWarning());
            ScrollView setup = new ScrollView(this);
            setup.addView(content);
            new AlertDialog.Builder(this).setTitle("Automatic check-in setup").setView(setup)
                    .setPositiveButton("Close", null).show();
        });
        return notice;
    }

    private int[] dailyCounts() {
        int enabled = 0, done = 0;
        for (CheckInService.Task t : CheckInService.TASKS) if (CheckInService.isOn(this, t)) {
            enabled++;
            if (CheckInService.doneToday(this, t)) done++;
        }
        return new int[]{done, enabled};
    }

    private View dailySummary(boolean available) {
        int[] counts = dailyCounts();
        LinearLayout c = card(BROWN);
        c.setPadding(dp(20), dp(20), dp(20), dp(16));
        c.addView(text(counts[1] > 0 && counts[0] == counts[1] ? "ALL CAUGHT UP" : "TODAY'S PROGRESS", 11, GOLD, true));
        TextView title = text(counts[1] == 0 ? "Your routine is paused" : counts[0] + " of " + counts[1] + " checked in", 25, Color.WHITE, true);
        title.setPadding(0, dp(8), 0, dp(12));
        c.addView(title);
        LinearLayout progress = new LinearLayout(this);
        for (CheckInService.Task t : CheckInService.TASKS) {
            View segment = new View(this);
            segment.setBackground(rounded(!CheckInService.isOn(this, t) ? 0xFF456257 : CheckInService.doneToday(this, t) ? GOLD : 0xFF718B7B, 4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(6), 1);
            lp.setMargins(0, 0, dp(5), 0);
            progress.addView(segment, lp);
        }
        progress.setContentDescription(counts[0] + " of " + counts[1] + " enabled apps completed");
        c.addView(progress);
        TextView next = text(available ? "Next: " + nextRun() + " · Edit time" : "Complete setup to begin", 13, 0xFFCEE1D4, false);
        next.setMinHeight(dp(48));
        next.setContentDescription("Daily run time " + CheckInService.runTime(this) + ". Edit time");
        next.setOnClickListener(v -> chooseRunTime());
        next.setPadding(0, dp(12), 0, dp(12));
        c.addView(next);
        TextView run = (TextView) runButton(available);
        run.setText(counts[1] > 0 && counts[0] == counts[1] ? "Run check-ins again" : "Check in now");
        run.setTextColor(BROWN);
        run.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22000000), rounded(GOLD, 12), null));
        run.setEnabled(available && counts[1] > 0);
        run.setAlpha(run.isEnabled() ? 1f : .45f);
        run.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
        c.addView(run);
        return c;
    }

    private View todayCard() {
        LinearLayout c = card(CARD);
        LinearLayout appHeading = new LinearLayout(this);
        appHeading.setGravity(Gravity.CENTER_VERTICAL);
        appHeading.addView(label("DAILY APPS"), new LinearLayout.LayoutParams(0, -2, 1));
        TextView help = text("How it works", 13, GREEN, true);
        help.setMinHeight(dp(48));
        help.setGravity(Gravity.CENTER_VERTICAL);
        help.setOnClickListener(v -> showScheduleHelp());
        appHeading.addView(help);
        c.addView(appHeading);
        List<HistoryEntry> history = RunHistory.read(this);
        for (CheckInService.Task t : CheckInService.TASKS) {
            boolean enabled = CheckInService.isOn(this, t), done = CheckInService.doneToday(this, t);
            boolean failed = false;
            for (HistoryEntry e : history) {
                if (!e.task.equals(RunHistory.dailyTask(t.pkg))) continue;
                String date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(e.started));
                failed = date.equals(CheckInService.today()) && HistoryEntry.needsAttention(e.visibleOutcome(CheckInService.activeHistoryId()));
                break;
            }
            String state = !enabled ? "Paused" : done ? "Done" : failed ? "Needs retry" : "Waiting";
            int color = !enabled ? GREY : done ? GREEN : failed ? RED : GREY;
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setMinimumHeight(dp(66));
            ImageView appIcon = new ImageView(this);
            try {
                appIcon.setImageDrawable(getPackageManager().getApplicationIcon(t.pkg));
            } catch (android.content.pm.PackageManager.NameNotFoundException missing) {
                appIcon.setImageResource(t.name.equals("Starbucks") ? R.drawable.ic_app_coffee : R.drawable.ic_app_shop);
                appIcon.setPadding(dp(8), dp(8), dp(8), dp(8));
            }
            appIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            appIcon.setBackground(rounded(t.name.equals("Starbucks") ? 0xFFE6EFE7 : 0xFFFFEDE2, 12));
            appIcon.setClipToOutline(true);
            line.addView(appIcon, new LinearLayout.LayoutParams(dp(40), dp(40)));
            LinearLayout details = vertical();
            details.setPadding(dp(12), 0, dp(6), 0);
            details.addView(text(t.name, 16, TEXT, true));
            details.addView(text(state, 12, color, false));
            line.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
            line.addView(appToggle(t));
            c.addView(line);
        }
        return c;
    }

    private View activityLink() {
        LinearLayout c = card(SOFT);
        List<HistoryEntry> entries = RunHistory.read(this);
        c.addView(text("Run history  >", 16, TEXT, true));
        String summary = "Check-ins and bill preparation will appear here.";
        if (!entries.isEmpty()) {
            HistoryEntry e = entries.get(0);
            summary = HistoryEntry.taskLabel(e.task) + " · " + HistoryEntry.title(e.visibleOutcome(CheckInService.activeHistoryId()))
                    + "\n" + new SimpleDateFormat("d MMM, h:mm a", Locale.US).format(new Date(e.started));
        }
        TextView detail = text(summary, 13, GREY, false);
        detail.setPadding(0, dp(6), 0, 0);
        c.addView(detail);
        c.setMinimumHeight(dp(72));
        c.setContentDescription("Run history. View results for the last seven days");
        c.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Run history")
                .setView(lastRunCard()).setPositiveButton("Close", null).show());
        return c;
    }

    private View helpCard() {
        LinearLayout c = card(CARD);
        c.addView(text("Help & Feedback", 17, TEXT, true));
        String version = "Version unavailable";
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
            version = "Version " + (info.versionName == null ? "unknown" : info.versionName) + " (" + code + ")";
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        TextView versionLabel = text(version, 13, GREY, false);
        versionLabel.setPadding(0, dp(4), 0, dp(4));
        c.addView(versionLabel);
        LinearLayout links = new LinearLayout(this);
        links.addView(supportLink("Setup help", "https://github.com/autober/daily-checkin/blob/main/INSTALL.md"), new LinearLayout.LayoutParams(0, dp(48), 1));
        links.addView(supportLink("Report bug", "https://github.com/autober/daily-checkin/issues/new?template=bug_report.yml"), new LinearLayout.LayoutParams(0, dp(48), 1));
        links.addView(supportLink("Suggest idea", "https://github.com/autober/daily-checkin/issues/new?template=improvement.yml"), new LinearLayout.LayoutParams(0, dp(48), 1));
        c.addView(links);
        c.addView(text("Reports are public. Never include bill references, account details, PINs, OTPs or unredacted screenshots.", 12, GREY, false));
        return c;
    }

    private TextView supportLink(String label, String url) {
        TextView link = text(label, 13, GREEN, true);
        link.setGravity(Gravity.CENTER);
        link.setContentDescription(label + ", opens in browser");
        link.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33146B50), null, rounded(CARD, 8)));
        link.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
            } catch (ActivityNotFoundException missing) {
                TextView address = text(url, 14, TEXT, false);
                address.setPadding(dp(20), dp(12), dp(20), dp(12));
                address.setTextIsSelectable(true);
                new AlertDialog.Builder(this).setTitle("Open this link in a browser")
                        .setView(address).setPositiveButton("Close", null).show();
            }
        });
        return link;
    }

    private android.widget.Switch appToggle(CheckInService.Task task) {
        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setChecked(CheckInService.isOn(this, task));
        toggle.setContentDescription(task.name + " automatic check-in");
        toggle.setMinHeight(dp(48));
        toggle.setMinimumWidth(dp(56));
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        toggle.setThumbTintList(new ColorStateList(states, new int[]{GREEN, 0xFF9BA79F}));
        toggle.setTrackTintList(new ColorStateList(states, new int[]{0x66146B50, 0x339BA79F}));
        toggle.setOnCheckedChangeListener((v, checked) -> {
            CheckInService.prefs(this).edit().putBoolean("on_" + task.pkg, checked).apply();
            if (CheckInService.instance != null) CheckInService.instance.sleepIfIdle();
            render();
        });
        return toggle;
    }

    private View accessibilityWarning() {
        LinearLayout c = card(AMBER_BG);
        c.addView(text("Accessibility is off", 16, TEXT, true));
        TextView why = text("The app can't tap check-in buttons for you until it's turned on.", 14, GREY, false);
        why.setPadding(0, dp(4), 0, dp(12));
        c.addView(why);
        c.addView(button("Turn on accessibility", BROWN,
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        return c;
    }

    private View setupCard() {
        LinearLayout c = card(AMBER_BG);
        c.addView(text("One-time setup needed", 16, TEXT, true));
        TextView why = text("Bank apps refuse to open while accessibility is on. After this setup the app "
                + "switches accessibility on only while checking in, then off again.\n\n"
                + "With the phone plugged into the PC, run:\n"
                + "adb shell pm grant com.dailycheckin.app android.permission.WRITE_SECURE_SETTINGS", 14, GREY, false);
        why.setTextIsSelectable(true);
        why.setPadding(0, dp(4), 0, 0);
        c.addView(why);
        return c;
    }

    private void chooseRunTime() {
        int minutes = CheckInService.runMinutes(this);
        new TimePickerDialog(this, (picker, hour, minute) -> {
            CheckInService.prefs(this).edit().putInt("run_minutes", hour * 60 + minute).apply();
            CheckInService.schedule(this);
            render();
        }, minutes / 60, minutes % 60, true).show();
    }

    private void showScheduleHelp() {
        new AlertDialog.Builder(this).setTitle("Your schedule")
                .setMessage("At the scheduled time, tap Proceed to start when unlocked. Later reminds you in an hour. Ignoring the prompt never starts a run. Failed apps may retry at a later unlock, up to 4 attempts a day.\n\nOn the 1st, bill preparation follows check-ins at the same time. After paying, tap I've paid to open the next unpaid bill.\n\nAccessibility switches off while waiting or idle when automatic switching is set up.")
                .setPositiveButton("Got it", null).show();
    }

    private android.widget.Switch monthlyToggle() {
        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setChecked(CheckInService.prefs(this).getBoolean("bill_enabled", false));
        toggle.setMinHeight(dp(48));
        toggle.setContentDescription("Automatically prepare bills on the 1st of every month");
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        toggle.setThumbTintList(new ColorStateList(states, new int[]{GREEN, 0xFF9BA79F}));
        toggle.setTrackTintList(new ColorStateList(states, new int[]{0x66146B50, 0x339BA79F}));
        toggle.setOnCheckedChangeListener((v, checked) -> {
            if (checked && !MonthlyBill.configured(this)) {
                toggle.setChecked(false);
                int empty = 0;
                editMonthlyBill(empty);
                return;
            }
            CheckInService.prefs(this).edit().putBoolean("bill_enabled", checked).apply();
            CheckInService.schedule(this);
            render();
        });
        return toggle;
    }

    private android.widget.Switch billToggle(int slot) {
        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setChecked(MonthlyBill.isOn(this, slot));
        toggle.setMinHeight(dp(48));
        toggle.setMinimumWidth(dp(56));
        toggle.setContentDescription(billName(slot) + " bill preparation");
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        toggle.setThumbTintList(new ColorStateList(states, new int[]{GREEN, 0xFF9BA79F}));
        toggle.setTrackTintList(new ColorStateList(states, new int[]{0x66146B50, 0x339BA79F}));
        toggle.setOnCheckedChangeListener((v, checked) -> {
            CheckInService.prefs(this).edit().putBoolean("bill_" + MonthlyBill.key(slot, "on"), checked).apply();
            if (CheckInService.instance != null) CheckInService.instance.sleepIfIdle();
            render();
        });
        return toggle;
    }

    private ImageView billIcon(int slot) {
        String code = MonthlyBill.value(this, slot, "biller");
        int drawable = code.equals("5454") ? R.drawable.ic_bill_power : code.equals("8888")
                ? R.drawable.ic_bill_internet : code.equals("68502") ? R.drawable.ic_bill_water : R.drawable.ic_bill_generic;
        int background = code.equals("5454") ? 0xFFFFEDE7 : code.equals("8888") ? 0xFFFFF0E0
                : code.equals("68502") ? 0xFFE7F0FA : 0xFFE6EFE7;
        ImageView icon = new ImageView(this);
        icon.setImageResource(drawable);
        if (dark) {
            background = code.equals("5454") ? 0xFF3D2D29 : code.equals("8888") ? 0xFF3B3125
                    : code.equals("68502") ? 0xFF253346 : 0xFF293C30;
            icon.setImageTintList(ColorStateList.valueOf(code.equals("5454") ? 0xFFFFB4A6 : code.equals("8888")
                    ? 0xFFFFBD83 : code.equals("68502") ? 0xFFA8CDFF : GREEN));
        }
        icon.setPadding(dp(8), dp(8), dp(8), dp(8));
        icon.setBackground(rounded(background, 12));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    private View runButton(boolean on) {
        TextView b = button("Check in now", on ? GREEN : 0xFFB0B0B0, v -> {
            if (CheckInService.instance != null) {
                CheckInService.instance.start(true);
            } else {
                CheckInService.prefs(this).edit().putBoolean("run_now", true).apply();
                CheckInService.enable(this); // runs once the system connects the service
            }
        });
        b.setEnabled(on);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        lp.setMargins(0, dp(4), 0, dp(16));
        b.setLayoutParams(lp);
        return b;
    }

    private View monthlyBillCard(boolean available) {
        LinearLayout section = vertical();
        int set = 0, paid = 0;
        for (int i = 0; i < MonthlyBill.BILLS; i++) if (MonthlyBill.configured(this, i)) {
            set++;
            if (MonthlyBill.month().equals(MonthlyBill.value(this, i, "paid_month"))) paid++;
        }
        LinearLayout summary = card(dark ? SOFT : 0xFFE7EEE2);
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(text(set == 0 ? "No bills added yet" : new SimpleDateFormat("MMMM", Locale.US).format(new Date()) + " · " + paid + " of " + set + " paid", 18, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        boolean scheduled = CheckInService.prefs(this).getBoolean("bill_enabled", false);
        heading.addView(monthlyToggle());
        summary.addView(heading);
        TextView schedule = text((scheduled ? "On" : "Off") + " · Every 1st at " + CheckInService.runTime(this) + " · Edit time", 13, GREY, false);
        schedule.setMinHeight(dp(40));
        schedule.setContentDescription("Bill preparation uses the daily run time " + CheckInService.runTime(this) + ". Edit shared time");
        schedule.setOnClickListener(v -> chooseRunTime());
        schedule.setPadding(0, dp(7), 0, 0);
        summary.addView(schedule);
        section.addView(summary);
        int firstEmpty = -1;
        for (int i = 0; i < MonthlyBill.BILLS; i++) {
            if (MonthlyBill.configured(this, i)) addBill(section, i, available);
            else if (firstEmpty < 0) firstEmpty = i;
        }
        if (firstEmpty >= 0) addBill(section, firstEmpty, available);
        TextView note = text("We look up your bill. You enter the amount and pay. After paying, tap “I've paid” to continue to the next bill.", 13, GREY, false);
        note.setPadding(dp(4), 0, dp(4), dp(8));
        section.addView(note);
        return section;
    }

    private String billName(int slot) {
        String code = MonthlyBill.value(this, slot, "biller");
        if (code.equals("5454")) return "TNB";
        if (code.equals("8888")) return "Unifi";
        if (code.equals("68502")) return "Indah Water";
        return "Bill " + (slot + 1);
    }

    private void addBill(LinearLayout section, int slot, boolean available) {
        boolean set = MonthlyBill.configured(this, slot);
        boolean enabled = MonthlyBill.isOn(this, slot);
        boolean paid = MonthlyBill.month().equals(MonthlyBill.value(this, slot, "paid_month"));
        String raw = MonthlyBill.value(this, slot, "status");
        String lower = raw.toLowerCase(Locale.US);
        boolean failed = lower.contains("failed") || lower.contains("could not") || lower.contains("interrupted") || lower.contains("error");
        boolean ready = !failed && raw.startsWith("Check Bill pressed.");
        LinearLayout c = card(CARD);
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        if (set) {
            LinearLayout.LayoutParams iconSize = new LinearLayout.LayoutParams(dp(40), dp(40));
            iconSize.setMargins(0, 0, dp(10), 0);
            heading.addView(billIcon(slot), iconSize);
        }
        LinearLayout titles = vertical();
        titles.addView(text(set ? billName(slot) : MonthlyBill.configured(this) ? "Add another bill" : "Add your first bill", 19, TEXT, true));
        String state = !enabled ? "Paused" : paid ? "Paid" : failed ? "Retry needed" : ready ? "To review" : "Unpaid";
        TextView subtitle = text(set ? state + " · Details" : "Add biller and reference details", 12, set && enabled ? GREEN : GREY, false);
        subtitle.setPadding(0, dp(3), 0, 0);
        titles.addView(subtitle);
        heading.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        if (set) heading.addView(billToggle(slot));
        else heading.addView(pill("Not set up", GREY));
        heading.setMinimumHeight(dp(48));
        if (set) {
            heading.setContentDescription(billName(slot) + " details. Edit bill or view preparation status");
            heading.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22146B50), null, rounded(CARD, 8)));
            heading.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(billName(slot))
                    .setItems(new String[]{"Edit bill details", "View preparation status"}, (d, which) -> {
                        if (which == 0) editMonthlyBill(slot);
                        else new AlertDialog.Builder(this).setTitle("Preparation status")
                                .setMessage(raw.isEmpty() ? "Ready to prepare. Payment has not been confirmed." : raw)
                                .setPositiveButton("Close", null).show();
                    }).show());
        }
        c.addView(heading);
        LinearLayout actions = new LinearLayout(this);
        actions.setPadding(0, dp(12), 0, 0);
        TextView prepare = button(set ? "Prepare bill" : "Add bill", GREEN, v -> {
            if (!set) { editMonthlyBill(slot); return; }
            if (!CheckInService.prepare(this, slot)) android.widget.Toast.makeText(this,
                    CheckInService.instance != null ? "Wait for the current run to finish." : "Complete accessibility setup first.", android.widget.Toast.LENGTH_LONG).show();
        });
        prepare.setEnabled(!set || available && enabled);
        prepare.setAlpha(prepare.isEnabled() ? 1f : .4f);
        prepare.setContentDescription((set ? "Prepare " : "Add ") + billName(slot));
        actions.addView(prepare, new LinearLayout.LayoutParams(0, dp(48), 1));
        if (set) {
            TextView edit = text("I've paid", 14, GREEN, true);
            edit.setGravity(Gravity.CENTER);
            edit.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33146B50), rounded(SECONDARY, 12), null));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(92), dp(48));
            lp.setMargins(dp(8), 0, 0, 0);
            actions.addView(edit, lp);
            edit.setContentDescription("Mark " + billName(slot) + " as paid");
            edit.setOnClickListener(v -> confirmPaid(slot));
        }
        c.addView(actions);
        section.addView(c);
    }

    private void confirmPaid(int slot) {
        new AlertDialog.Builder(this).setTitle("Have you paid " + billName(slot) + "?")
                .setMessage("Only mark paid after ShopeePay confirms a successful payment. The next unpaid bill then opens.")
                .setNegativeButton("Cancel", null).setPositiveButton("I've paid", (d, w) -> {
                    MonthlyBill.paid(this, slot, MonthlyBill.month());
                    render();
                }).show();
    }

    private void editMonthlyBill(int slot) {
        LinearLayout form = vertical();
        form.setPadding(dp(24), dp(8), dp(24), 0);
        form.addView(text("Biller code", 14, TEXT, true));
        EditText biller = new EditText(this);
        biller.setSingleLine(true);
        biller.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        biller.setText(MonthlyBill.value(this, slot, "biller"));
        form.addView(biller);
        form.addView(text("Ref-1", 14, TEXT, true));
        EditText ref = new EditText(this);
        ref.setSingleLine(true);
        ref.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        ref.setText(MonthlyBill.value(this, slot, "ref1"));
        form.addView(ref);
        form.addView(text("Ref-2 (optional)", 14, TEXT, true));
        EditText ref2 = new EditText(this);
        ref2.setSingleLine(true);
        ref2.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        ref2.setText(MonthlyBill.value(this, slot, "ref2"));
        form.addView(ref2);
        form.addView(text("Use the details printed on your bill. Saving enables preparation on the 1st. Payment remains manual.", 13, GREY, false));
        ScrollView formScroll = new ScrollView(this);
        formScroll.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(billName(slot) + " details")
                .setView(formScroll).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String b = biller.getText().toString().trim(), r = ref.getText().toString().trim(), r2 = ref2.getText().toString().trim();
            if (!b.matches("[0-9]{1,20}")) { biller.setError("Enter the biller code from your bill"); return; }
            if (r.isEmpty() || r.length() > 100) { ref.setError("Enter Ref-1 from your bill"); return; }
            if (r2.length() > 100) { ref2.setError("Ref-2 is too long"); return; }
            CheckInService.prefs(this).edit().putString("bill_" + MonthlyBill.key(slot, "biller"), b).putString("bill_" + MonthlyBill.key(slot, "ref1"), r)
                    .putString("bill_" + MonthlyBill.key(slot, "ref2"), r2)
                    .putBoolean("bill_enabled", true).putString("bill_" + MonthlyBill.key(slot, "status"), "Saved. Payment must be completed manually.")
                    .apply();
            CheckInService.schedule(this);
            dialog.dismiss();
            render();
        }));
        dialog.show();
    }

    private View lastRunCard() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = vertical();
        content.setPadding(dp(16), dp(8), dp(16), dp(8));
        scroll.addView(content);
        content.addView(text("Last 7 days · Up to 100 attempts · Stored on this phone", 12, GREY, false));
        List<HistoryEntry> entries = RunHistory.read(this);
        if (entries.isEmpty()) {
            TextView empty = text("No history yet\nNew attempts will appear here after this update.", 15, GREY, false);
            empty.setPadding(0, dp(20), 0, dp(20));
            content.addView(empty);
        }
        String previousDay = "";
        for (HistoryEntry e : entries) {
            String day = new SimpleDateFormat("EEE, d MMM yyyy", Locale.US).format(new Date(e.started));
            if (!day.equals(previousDay)) {
                TextView heading = label(day.toUpperCase(Locale.US));
                heading.setPadding(0, dp(20), 0, dp(10));
                content.addView(heading);
                previousDay = day;
            }
            String outcome = e.visibleOutcome(CheckInService.activeHistoryId());
            LinearLayout item = card(SOFT);
            item.addView(text(HistoryEntry.taskLabel(e.task), 16, TEXT, true));
            item.addView(text(new SimpleDateFormat("h:mm a", Locale.US).format(new Date(e.started)), 12, GREY, false));
            TextView status = text(HistoryEntry.title(outcome), 15,
                    HistoryEntry.needsAttention(outcome) ? RED : outcome.equals("done") ? GREEN : TEXT, true);
            status.setPadding(0, dp(10), 0, dp(4));
            item.addView(status);
            item.addView(text(HistoryEntry.detail(outcome), 13, GREY, false));
            content.addView(item);
        }
        return scroll;
    }

    // ---- helpers ----

    private String nextRun() {
        int m = CheckInService.runMinutes(this);
        Calendar now = Calendar.getInstance();
        boolean allDone = true;
        for (CheckInService.Task t : CheckInService.TASKS) {
            allDone &= !CheckInService.isOn(this, t) || CheckInService.doneToday(this, t);
        }
        boolean laterToday = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) < m;
        return (laterToday && !allDone ? "today " : "tomorrow ") + CheckInService.runTime(this);
    }

    private LinearLayout card(int color) {
        LinearLayout c = vertical();
        c.setBackground(rounded(color, 16));
        c.setElevation(0);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(12));
        c.setLayoutParams(lp);
        return c;
    }

    private View row(String name, View right) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(56));
        TextView n = text(name, 16, TEXT, false);
        r.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(right);
        return r;
    }

    private TextView pill(String s, int color) {
        TextView p = text(s, 13, color, true);
        p.setBackground(rounded((color & 0x00FFFFFF) | 0x1F000000, 50));
        p.setPadding(dp(12), dp(5), dp(12), dp(5));
        return p;
    }

    private TextView label(String s) {
        TextView l = text(s, 12, GREY, true);
        l.setLetterSpacing(0.08f);
        l.setPadding(0, 0, 0, dp(6));
        return l;
    }

    private TextView button(String s, int color, View.OnClickListener click) {
        TextView b = text(s, 16, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), rounded(color == GREEN ? ACTION : color, 12), null));
        b.setOnClickListener(click);
        return b;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setFontFeatureSettings("kern");
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif" + (bold ? "-medium" : ""), Typeface.NORMAL));
        return t;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
