package com.example.airtelquickbalance;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public final class UssdAccessibilityService extends AccessibilityService {
    private static final String PREFS = "balance";

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!p.getBoolean("pending", false)) return;
        if (System.currentTimeMillis() > p.getLong("deadline", 0)) {
            p.edit().putBoolean("pending", false)
                    .putString("status", "Timed out before Airtel returned the balance.").apply();
            return;
        }
        if (event.getPackageName() != null
                && getPackageName().contentEquals(event.getPackageName())) return;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        String screen = root == null ? "" : collectText(root);
        String eventScreen = eventText(event);
        if (!eventScreen.isEmpty() && !screen.contains(eventScreen)) {
            screen = screen.isEmpty() ? eventScreen : screen + "\n" + eventScreen;
        }
        if (screen.isEmpty()) return;

        BalanceParser.Result result = BalanceParser.parse(screen);
        if (result != null) {
            p.edit()
                    .putBoolean("pending", false)
                    .putString("last_balance", result.balance)
                    .putString("last_validity", result.validity)
                    .putLong("last_checked", System.currentTimeMillis())
                    .putString("last_seen", screen)
                    .putString("status", "Balance updated from Airtel.")
                    .apply();
            return;
        }

        int step = p.getInt("step", 0);
        if (step >= BalanceParser.STEP_NAMES.length) {
            p.edit().putString("last_seen", screen)
                    .putString("status", "Waiting for Airtel's final balance.").apply();
            return;
        }

        String number = BalanceParser.optionNumber(screen, step);
        if (number == null) {
            if (screen.toLowerCase(java.util.Locale.ROOT).contains("bal")
                    || screen.toLowerCase(java.util.Locale.ROOT).contains("valid")) {
                p.edit().putString("last_seen", screen)
                        .putString("status", "Waiting for " + BalanceParser.STEP_NAMES[step]
                                + ". If the menu differs, reply manually.").apply();
            }
            return;
        }
        if (screen.equals(p.getString("last_menu", ""))) return;

        p.edit().putString("last_seen", screen).putString("last_menu", screen)
                .putInt("step", step + 1).apply();
        if (root == null) {
            p.edit().putString("status", "Reply " + number + " manually; this dialog is not accessible.").apply();
            return;
        }

        AccessibilityNodeInfo input = findEditable(root);
        if (input == null) {
            p.edit().putString("status", "Reply " + number + " manually; no reply field was found.").apply();
            return;
        }
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, number);
        if (!input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            p.edit().putString("status", "Reply " + number + " manually; text entry was blocked.").apply();
            return;
        }

        AccessibilityNodeInfo currentRoot = getRootInActiveWindow();
        if (clickSend(currentRoot == null ? root : currentRoot)) {
            p.edit().putString("status", "Sent " + number + " for "
                    + BalanceParser.STEP_NAMES[step] + ".").apply();
        } else {
            p.edit().putString("status", "Reply " + number
                    + " is entered; tap Send manually.").apply();
        }
    }

    private String eventText(AccessibilityEvent event) {
        StringBuilder out = new StringBuilder();
        for (CharSequence value : event.getText()) {
            if (value != null) out.append(value).append('\n');
        }
        return out.toString().trim();
    }

    private String collectText(AccessibilityNodeInfo node) {
        StringBuilder out = new StringBuilder();
        appendText(node, out);
        return out.toString().trim();
    }

    private void appendText(AccessibilityNodeInfo node, StringBuilder out) {
        if (node == null) return;
        if (!node.isEditable()) {
            CharSequence value = node.getText();
            if (value == null) value = node.getContentDescription();
            if (value != null && value.length() > 0) out.append(value).append('\n');
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            appendText(node.getChild(i), out);
        }
    }

    private AccessibilityNodeInfo findEditable(AccessibilityNodeInfo node) {
        if (node == null) return null;
        CharSequence className = node.getClassName();
        if (node.isEditable() || (className != null
                && "android.widget.EditText".contentEquals(className))) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = findEditable(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    private boolean clickSend(AccessibilityNodeInfo node) {
        if (node == null) return false;
        CharSequence value = node.getText();
        if (value == null) value = node.getContentDescription();
        if (value != null) {
            String label = value.toString().trim().toLowerCase(java.util.Locale.ROOT);
            if (label.equals("send") || label.equals("reply") || label.equals("ok")) {
                AccessibilityNodeInfo candidate = node;
                while (candidate != null) {
                    if (candidate.isClickable()
                            && candidate.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
                    candidate = candidate.getParent();
                }
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            if (clickSend(node.getChild(i))) return true;
        }
        return false;
    }

    @Override public void onInterrupt() {
        // A pending check expires after 90 seconds. The saved balance is retained.
    }
}
