package com.example.airtelquickbalance;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int CALL_REQUEST = 100;
    private static final String PREFS = "balance";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView balanceView;
    private TextView validityView;
    private TextView checkedView;
    private TextView statusView;
    private TextView screenView;

    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            render();
            handler.postDelayed(this, 700);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int gap = (int) (20 * getResources().getDisplayMetrics().density);
        column.setPadding(gap, gap, gap, gap);
        scroll.addView(column);

        TextView title = addText(column, "Airtel Quick Balance", 25);
        title.setPadding(0, 0, 0, gap);
        addText(column, "Last Airtel response", 14);
        balanceView = addText(column, "--", 34);
        validityView = addText(column, "Validity: --", 18);
        checkedView = addText(column, "Last checked: never", 14);
        statusView = addText(column, "Ready", 16);
        statusView.setPadding(0, gap, 0, gap / 2);

        Button check = new Button(this);
        check.setText("Check balance with *123#");
        check.setOnClickListener(v -> beginCheck());
        column.addView(check);

        Button enable = new Button(this);
        enable.setText("Enable menu helper");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        column.addView(enable);

        addText(column,
                "The menu helper follows Airtel's O/G Validity → Bal → Balance → Other Balance path after you tap Check. "
                + "It runs for at most 90 seconds. If your phone asks which SIM to use, choose Airtel.", 14);
        addText(column, "Last USSD screen:", 14).setPadding(0, gap, 0, 0);
        screenView = addText(column, "--", 13);
        setContentView(scroll);
        render();
    }

    private TextView addText(LinearLayout parent, String text, int sp) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(sp);
        view.setPadding(0, 0, 0, 8);
        parent.addView(view);
        return view;
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(refresh);
        handler.post(refresh);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void beginCheck() {
        if (!menuHelperEnabled()) {
            prefs().edit().putString("status", "Enable the menu helper, then return and tap Check balance.").apply();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return;
        }
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.CALL_PHONE }, CALL_REQUEST);
            return;
        }
        launchCheck();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == CALL_REQUEST) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                launchCheck();
            } else {
                prefs().edit().putString("status", "Phone permission is needed to dial *123#.").apply();
            }
        }
    }

    private boolean menuHelperEnabled() {
        AccessibilityManager manager =
                (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        ComponentName component = new ComponentName(this, UssdAccessibilityService.class);
        List<AccessibilityServiceInfo> enabled =
                manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
        for (AccessibilityServiceInfo service : enabled) {
            if (component.equals(ComponentName.unflattenFromString(service.getId()))) return true;
        }
        return false;
    }

    private void launchCheck() {
        prefs().edit()
                .putBoolean("pending", true)
                .putLong("deadline", System.currentTimeMillis() + 90000)
                .putInt("step", 0)
                .putString("last_menu", "")
                .putString("last_seen", "")
                .putString("status", "Dialling *123#; waiting for Airtel's menu.")
                .apply();
        Intent call = new Intent(Intent.ACTION_CALL, Uri.fromParts("tel", "*123#", null));
        try {
            startActivity(call);
        } catch (SecurityException | android.content.ActivityNotFoundException error) {
            prefs().edit()
                    .putBoolean("pending", false)
                    .putString("status", "Could not dial *123#: " + error.getClass().getSimpleName())
                    .apply();
        }
    }

    private void render() {
        SharedPreferences p = prefs();
        if (p.getBoolean("pending", false) && System.currentTimeMillis() > p.getLong("deadline", 0)) {
            p.edit().putBoolean("pending", false)
                    .putString("status", "Timed out. Check the last USSD screen below.").apply();
        }
        balanceView.setText(p.getString("last_balance", "--"));
        validityView.setText("Validity: " + p.getString("last_validity", "--"));
        long checked = p.getLong("last_checked", 0);
        checkedView.setText("Last checked: " + (checked == 0 ? "never"
                : DateFormat.getDateTimeInstance().format(new Date(checked))));
        statusView.setText(p.getString("status", "Ready"));
        screenView.setText(p.getString("last_seen", "--"));
    }
}
