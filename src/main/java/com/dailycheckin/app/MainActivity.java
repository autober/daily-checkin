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
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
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
    private int page = TABS;
    private static final int TABS = 0, HISTORY = 1, HELP = 2;
    private final int[] scrollY = new int[4]; // Daily, Bills, history, help
    private ScrollView shownScroll;
    private int shownKey;

    @Override protected void onCreate(Bundle b) {
        dark = CheckInService.prefs(this).getBoolean("dark_theme", false);
        setTheme(dark ? R.style.AppDark : R.style.AppLight);
        applyPalette();
        super.onCreate(b);
        if (b != null) selectedTab = Math.max(0, Math.min(1, b.getInt("selected_tab", 0)));
        if (b != null) page = b.getInt("page", TABS);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 0);
        render(); // creates the window's decor view, needed before touching insets below
        // Edge-to-edge: match system-bar icon contrast to the app's chosen theme.
        if (Build.VERSION.SDK_INT >= 30) {
            int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            getWindow().getInsetsController().setSystemBarsAppearance(dark ? 0 : light, light);
        } else getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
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
        state.putInt("page", page);
        super.onSaveInstanceState(state);
    }

    private void openPage(int next) {
        if (next != TABS) scrollY[next + 1] = 0;
        page = next;
        render();
    }

    @Override public void onBackPressed() {
        if (page != TABS) openPage(TABS);
        else super.onBackPressed();
    }

    private void render() {
        if (shownScroll != null && shownScroll.isLaidOut()) scrollY[shownKey] = shownScroll.getScrollY();
        LinearLayout shell = vertical();
        shell.setBackgroundColor(BG);
        shell.addView(page == TABS ? header() : pageHeader(page == HISTORY ? "Run history" : "Help & feedback"));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = vertical();
        body.setPadding(dp(20), dp(8), dp(20), dp(16) + (page == TABS ? 0 : insetBottom));
        boolean on = CheckInService.instance != null, auto = CheckInService.canControl(this);
        if (auto) CheckInService.schedule(this);
        if (page == HISTORY) {
            historyPage(body);
        } else if (page == HELP) {
            helpPage(body);
        } else if (selectedTab == 0) {
            if (!auto && !on) body.addView(setupNotice());
            body.addView(dailySummary(on || auto));
            body.addView(todayCard());
            body.addView(historyLink());
            body.addView(helpLink());
        } else {
            if (!on && !auto) body.addView(setupNotice());
            body.addView(monthlyBillCard(on || auto));
        }
        scroll.addView(body);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (page == TABS) shell.addView(navigation());
        setContentView(shell);
        shownScroll = scroll;
        shownKey = page == TABS ? selectedTab : page + 1;
        int y = scrollY[shownKey];
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private View pageHeader(String name) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(8), insetTop + dp(8), dp(20), dp(8));
        ImageView back = icon(R.drawable.ic_back, TEXT);
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        back.setContentDescription("Back");
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33146B50), null, rounded(CARD, 24)));
        back.setOnClickListener(v -> openPage(TABS));
        h.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = text(name, 22, TEXT, true);
        title.setPadding(dp(4), 0, 0, 0);
        if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        h.addView(title);
        return h;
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
        LinearLayout next = new LinearLayout(this);
        next.setGravity(Gravity.CENTER_VERTICAL);
        next.setPadding(0, dp(8), 0, dp(8));
        next.addView(text(available ? "Next: " + nextRun() : "Complete setup to begin", 14, 0xFFCEE1D4, false), new LinearLayout.LayoutParams(0, -2, 1));
        next.addView(editButton("Change time", "Change daily run time, now " + CheckInService.runTime(this), GOLD, 0x1FFFFFFF, v -> chooseRunTime()));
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
            line.addView(appIcon(t), new LinearLayout.LayoutParams(dp(40), dp(40)));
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

    private ImageView appIcon(CheckInService.Task t) {
        ImageView icon = new ImageView(this);
        try {
            icon.setImageDrawable(getPackageManager().getApplicationIcon(t.pkg));
        } catch (android.content.pm.PackageManager.NameNotFoundException missing) {
            icon.setImageResource(t.name.equals("Starbucks") ? R.drawable.ic_app_coffee : R.drawable.ic_app_shop);
            icon.setPadding(dp(8), dp(8), dp(8), dp(8));
        }
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.setBackground(rounded(t.name.equals("Starbucks") ? 0xFFE6EFE7 : 0xFFFFEDE2, 12));
        icon.setClipToOutline(true);
        return icon;
    }

    private ImageView icon(int drawable, int color) {
        ImageView icon = new ImageView(this);
        icon.setImageResource(drawable);
        icon.setImageTintList(ColorStateList.valueOf(color));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    /** Tappable row: icon tile, title, one line of help, and a trailing arrow. */
    private LinearLayout linkRow(int drawable, String name, String note, int noteColor, int arrow) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(72));
        r.setPadding(dp(16), dp(12), dp(16), dp(12));
        ImageView tile = icon(drawable, GREEN);
        tile.setPadding(dp(9), dp(9), dp(9), dp(9));
        tile.setBackground(rounded(SOFT, 12));
        r.addView(tile, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout words = vertical();
        words.setPadding(dp(12), 0, dp(12), 0);
        words.addView(text(name, 16, TEXT, true));
        TextView detail = text(note, 13, noteColor, false);
        detail.setPadding(0, dp(2), 0, 0);
        words.addView(detail);
        r.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(icon(arrow, GREY), new LinearLayout.LayoutParams(dp(20), dp(20)));
        return r;
    }

    /** Whole card is the button, so its rows carry no side padding of their own. */
    private LinearLayout linkCard() {
        LinearLayout c = card(CARD);
        c.setPadding(0, 0, 0, 0);
        c.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22146B50), rounded(CARD, 16), null));
        c.setClipToOutline(true);
        return c;
    }

    private View historyLink() {
        List<HistoryEntry> entries = RunHistory.read(this);
        LinearLayout c = linkCard();
        c.addView(linkRow(R.drawable.ic_clock, "Run history", historySummary(entries),
                failedToday(entries) ? RED : GREY, R.drawable.ic_chevron));
        View week = weekStrip(entries);
        week.setPadding(dp(8), 0, dp(8), dp(16));
        c.addView(week);
        c.setOnClickListener(v -> openPage(HISTORY));
        return c;
    }

    private View helpLink() {
        LinearLayout c = linkCard();
        c.addView(linkRow(R.drawable.ic_guide, "Help & feedback", "Setup, problems and ideas", GREY, R.drawable.ic_chevron));
        c.setOnClickListener(v -> openPage(HELP));
        return c;
    }

    private void helpPage(LinearLayout body) {
        String repo = "https://github.com/autober/daily-checkin/";
        LinearLayout help = linkCard();
        LinearLayout how = linkRow(R.drawable.ic_clock, "How it works", "When check-ins run, and what Later does", GREY, R.drawable.ic_chevron);
        how.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22146B50), null, rounded(CARD, 0)));
        how.setOnClickListener(v -> showScheduleHelp());
        help.addView(how);
        help.addView(supportLink(R.drawable.ic_guide, "Setup guide", "Install the app and turn on automatic runs", repo + "blob/main/INSTALL.md"));
        body.addView(section("GET HELP"));
        body.addView(help);

        LinearLayout feedback = linkCard();
        feedback.addView(supportLink(R.drawable.ic_bug, "Report a problem", "Something failed or looks wrong", repo + "issues/new?template=bug_report.yml"));
        feedback.addView(supportLink(R.drawable.ic_idea, "Suggest an idea", "Tell us what would make it better", repo + "issues/new?template=improvement.yml"));
        LinearLayout warning = new LinearLayout(this);
        warning.setBackgroundColor(AMBER_BG);
        warning.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout words = vertical();
        words.addView(text("Anyone can read what you send", 14, TEXT, true));
        TextView never = text("Leave out bill references, account details, PINs and OTPs. Cover them in screenshots too.", 13, TEXT, false);
        never.setPadding(0, dp(2), 0, 0);
        words.addView(never);
        warning.addView(icon(R.drawable.ic_alert, TEXT), new LinearLayout.LayoutParams(dp(20), dp(20)));
        words.setPadding(dp(8), 0, 0, 0);
        warning.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        feedback.addView(warning);
        body.addView(section("SEND FEEDBACK"));
        body.addView(feedback);

        String version = "Version unavailable";
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
            version = "Version " + (info.versionName == null ? "unknown" : info.versionName) + " (" + code + ")";
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        TextView versionLabel = text(version, 13, GREY, false);
        versionLabel.setGravity(Gravity.CENTER);
        versionLabel.setTextIsSelectable(true); // people copy it into a bug report
        versionLabel.setPadding(0, dp(8), 0, dp(8));
        body.addView(versionLabel);
    }

    private TextView section(String name) {
        TextView heading = label(name);
        heading.setPadding(dp(4), dp(12), dp(4), dp(8));
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        return heading;
    }

    private View supportLink(int drawable, String label, String note, String url) {
        View link = linkRow(drawable, label, note, GREY, R.drawable.ic_external);
        link.setContentDescription(label + ". " + note + ". Opens in browser");
        link.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22146B50), null, rounded(CARD, 0)));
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
                + "adb shell pm grant " + getPackageName() + " android.permission.WRITE_SECURE_SETTINGS", 14, GREY, false);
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
                .setMessage("At the scheduled time, tap Proceed to start when unlocked. Later, or swiping the prompt away, reminds you in an hour. Ignoring the prompt never starts a run. Failed apps may retry at a later unlock, up to 4 attempts a day.\n\nOn the 1st, bill preparation follows check-ins at the same time. After paying, tap I've paid to open the next unpaid bill.\n\nAccessibility switches off while waiting or idle when automatic switching is set up.")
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

    private ImageView billIcon(String code) {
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
        boolean scheduled = CheckInService.prefs(this).getBoolean("bill_enabled", false);
        summary.addView(shopeePayRow());
        summary.addView(text(set == 0 ? "No bills added yet" : new SimpleDateFormat("MMMM", Locale.US).format(new Date()) + " · " + paid + " of " + set + " paid", 18, TEXT, true));
        summary.addView(settingRow("Prepare on the 1st", scheduled ? "On, every month" : "Off", monthlyToggle()));
        summary.addView(settingRow("Starts at " + CheckInService.runTime(this), "Same time as daily check-ins",
                editButton("Change time", "Change start time, now " + CheckInService.runTime(this), GREEN, CARD, v -> chooseRunTime())));
        section.addView(summary);
        int firstEmpty = -1;
        for (int i = 0; i < MonthlyBill.BILLS; i++) {
            if (MonthlyBill.configured(this, i)) addBill(section, i, available);
            else if (firstEmpty < 0) firstEmpty = i;
        }
        if (firstEmpty >= 0) addBill(section, firstEmpty, available);
        TextView note = text("We look up your bill with JomPAY. You enter the amount and pay in ShopeePay. After paying, tap “I've paid” to continue to the next bill.", 13, GREY, false);
        note.setPadding(dp(4), 0, dp(4), dp(8));
        section.addView(note);
        return section;
    }

    /** Says up front which app and payment service every bill goes through. */
    private View shopeePayRow() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, 0, 0, dp(12));
        for (CheckInService.Task t : CheckInService.TASKS) if (t.pkg.equals("com.shopeepay.my"))
            r.addView(appIcon(t), new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout words = vertical();
        words.setPadding(dp(12), 0, 0, 0);
        words.addView(text("ShopeePay JomPAY", 16, TEXT, true));
        words.addView(text("All bills here open in the ShopeePay app", 13, GREY, false));
        r.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        return r;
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
            heading.addView(billIcon(MonthlyBill.value(this, slot, "biller")), iconSize);
        }
        LinearLayout titles = vertical();
        titles.addView(text(set ? billName(slot) : MonthlyBill.configured(this) ? "Add another bill" : "Add your first bill", 19, TEXT, true));
        String state = !enabled ? "Paused" : paid ? "Paid" : failed ? "Retry needed" : ready ? "To review" : "Unpaid";
        TextView subtitle = text(set ? state : "Add JomPAY biller code and references", 13,
                !set || !enabled ? GREY : paid ? GREEN : failed ? RED : GREY, false);
        subtitle.setPadding(0, dp(3), 0, 0);
        titles.addView(subtitle);
        heading.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        if (set) {
            heading.addView(editButton("Edit", "Edit " + billName(slot) + " bill details", GREEN, SECONDARY, v -> editMonthlyBill(slot)));
            heading.addView(billToggle(slot));
        } else heading.addView(pill("Not set up", GREY));
        heading.setMinimumHeight(dp(48));
        c.addView(heading);
        if (set && enabled && !paid && (failed || ready)) {
            TextView next = text(ready ? HistoryEntry.nextStep("bill_ready") : raw, 13, GREY, false);
            next.setPadding(0, dp(8), 0, 0);
            c.addView(next);
        }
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
        form.addView(text("JomPAY biller code", 14, TEXT, true));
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
        form.addView(text("Use the JomPAY details printed on your bill. Saving enables preparation on the 1st. Payment remains manual.", 13, GREY, false));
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

    private static String day(String format, long time) {
        return new SimpleDateFormat(format, Locale.US).format(new Date(time));
    }

    private static List<HistoryEntry> onDay(List<HistoryEntry> entries, long time) {
        List<HistoryEntry> found = new ArrayList<>();
        for (HistoryEntry e : entries) if (day("yyyyMMdd", e.started).equals(day("yyyyMMdd", time))) found.add(e);
        return found;
    }

    /** Noon of each of the last seven days, oldest first (noon stays on the right date). */
    private static long[] week() {
        long[] days = new long[7];
        for (int i = 0; i < 7; i++) {
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, 12);
            c.add(Calendar.DATE, i - 6);
            days[i] = c.getTimeInMillis();
        }
        return days;
    }

    private int failedDays(List<HistoryEntry> entries) {
        int failed = 0;
        for (long d : week()) if (HistoryEntry.dayState(onDay(entries, d), CheckInService.activeHistoryId()).equals("attention")) failed++;
        return failed;
    }

    private String historySummary(List<HistoryEntry> entries) {
        if (entries.isEmpty()) return "No runs yet";
        int failed = failedDays(entries);
        return failedToday(entries) ? "Today needs a look" : failed == 0 ? "No problems recorded"
                : failed == 1 ? "1 day had a problem" : failed + " days had a problem";
    }

    /** Only today's failures ask for attention; older ones can no longer be retried. */
    private boolean failedToday(List<HistoryEntry> entries) {
        return HistoryEntry.dayState(onDay(entries, System.currentTimeMillis()), CheckInService.activeHistoryId()).equals("attention");
    }

    private View weekStrip(List<HistoryEntry> entries) {
        LinearLayout strip = new LinearLayout(this);
        for (long d : week()) {
            String state = HistoryEntry.dayState(onDay(entries, d), CheckInService.activeHistoryId());
            boolean today = day("yyyyMMdd", d).equals(day("yyyyMMdd", System.currentTimeMillis()));
            boolean failed = state.equals("attention"), ok = state.equals("ok"), running = state.equals("running");
            LinearLayout column = vertical();
            column.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView name = text(today ? "Today" : day("EEE", d), 12, today ? TEXT : GREY, today);
            name.setGravity(Gravity.CENTER);
            name.setSingleLine(true);
            column.addView(name);
            ImageView mark = icon(failed ? R.drawable.ic_alert : running ? R.drawable.ic_clock : R.drawable.ic_check, failed || ok ? CARD : GREEN);
            if (state.equals("none")) mark.setImageDrawable(null);
            mark.setPadding(dp(6), dp(6), dp(6), dp(6));
            mark.setBackground(rounded(failed ? RED : ok ? GREEN : SOFT, 14));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(28), dp(28));
            size.setMargins(0, dp(6), 0, 0);
            column.addView(mark, size);
            column.setContentDescription(day("EEEE", d) + ": " + (failed ? "needs a look" : ok ? "done" : running ? "in progress" : "no runs"));
            strip.addView(column, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return strip;
    }

    private void historyPage(LinearLayout body) {
        List<HistoryEntry> entries = RunHistory.read(this);
        LinearLayout week = card(CARD);
        week.setPadding(dp(8), dp(16), dp(8), dp(16));
        TextView summary = text(historySummary(entries), 18, failedToday(entries) ? RED : TEXT, true);
        summary.setPadding(dp(8), 0, dp(8), dp(16));
        week.addView(summary);
        week.addView(weekStrip(entries));
        body.addView(week);

        long[] days = week();
        for (int i = days.length - 1; i >= 0; i--) {
            List<HistoryEntry> runs = onDay(entries, days[i]);
            if (runs.isEmpty()) continue;
            body.addView(section(i == 6 ? "TODAY" : i == 5 ? "YESTERDAY" : day("EEEE, d MMM", days[i]).toUpperCase(Locale.US)));
            LinearLayout c = card(CARD);
            c.setPadding(dp(16), dp(6), dp(16), dp(6));
            List<String> shown = new ArrayList<>();
            for (HistoryEntry e : runs) {
                // Say what to do next only where it still helps: the newest try, today or for a bill.
                boolean latest = !shown.contains(e.task);
                c.addView(historyRow(e, latest, latest && (i == 6 || e.task.startsWith("bill_"))));
                shown.add(e.task);
            }
            body.addView(c);
        }
        TextView note = text(entries.isEmpty() ? "Results show up here after your next check-in." : "Kept for 7 days, only on this phone.", 13, GREY, false);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, dp(8), 0, dp(8));
        body.addView(note);
    }

    private View historyRow(HistoryEntry e, boolean latest, boolean advise) {
        String outcome = e.visibleOutcome(CheckInService.activeHistoryId());
        boolean failed = HistoryEntry.needsAttention(outcome), done = outcome.equals("done");
        int color = !latest ? GREY : failed ? RED : done ? GREEN : TEXT;
        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, dp(10), 0, dp(10));
        ImageView picture = null;
        for (CheckInService.Task t : CheckInService.TASKS) if (RunHistory.dailyTask(t.pkg).equals(e.task)) picture = appIcon(t);
        if (picture == null) picture = billIcon(e.task.equals("bill_tnb") ? "5454" : e.task.equals("bill_unifi") ? "8888" : e.task.equals("bill_water") ? "68502" : "");
        r.addView(picture, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout words = vertical();
        words.setPadding(dp(12), 0, 0, 0);
        LinearLayout top = new LinearLayout(this);
        top.addView(text(HistoryEntry.taskLabel(e.task), 16, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(text(day("h:mm a", e.started), 13, GREY, false));
        words.addView(top);
        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(0, dp(2), 0, 0);
        LinearLayout.LayoutParams mark = new LinearLayout.LayoutParams(dp(16), dp(16));
        mark.setMargins(0, 0, dp(4), 0);
        status.addView(icon(failed ? R.drawable.ic_alert : done ? R.drawable.ic_check : R.drawable.ic_clock, color), mark);
        status.addView(text(HistoryEntry.title(outcome), 14, color, latest));
        words.addView(status);
        String next = advise ? HistoryEntry.nextStep(outcome) : "";
        if (!next.isEmpty()) {
            TextView hint = text(next, 13, GREY, false);
            hint.setPadding(0, dp(4), 0, 0);
            words.addView(hint);
        }
        r.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        return r;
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

    private View settingRow(String name, String note, View right) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(56));
        LinearLayout words = vertical();
        words.setPadding(0, dp(4), dp(8), dp(4));
        words.addView(text(name, 15, TEXT, true));
        words.addView(text(note, 13, GREY, false));
        r.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(right);
        return r;
    }

    /** Small pencil button: anything the user can change gets one, instead of tappable plain text. */
    private TextView editButton(String name, String description, int color, int background, View.OnClickListener click) {
        TextView b = text(name, 12, color, true);
        android.graphics.drawable.Drawable pencil = getDrawable(R.drawable.ic_edit).mutate();
        pencil.setTint(color);
        pencil.setBounds(0, 0, dp(14), dp(14));
        b.setCompoundDrawablesRelative(pencil, null, null, null);
        b.setCompoundDrawablePadding(dp(4));
        b.setGravity(Gravity.CENTER);
        // 48dp to touch, 30dp to look at
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33146B50),
                new android.graphics.drawable.InsetDrawable(rounded(background, 10), 0, dp(9), 0, dp(9)), null));
        b.setPadding(dp(9), 0, dp(10), 0);
        b.setMinHeight(dp(48));
        b.setContentDescription(description);
        b.setOnClickListener(click);
        return b;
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
