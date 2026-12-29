package com.example.airtelquickbalance;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class BalanceParser {
    private static final Pattern BALANCE = Pattern.compile(
            "(?i)\\bBal\\s*:\\s*([0-9]+(?:[.,][0-9]+)?)\\s*(KB|MB|GB)\\b");
    private static final Pattern VALIDITY = Pattern.compile(
            "(?i)\\bVal\\s*:\\s*([^\\r\\n]+)");
    private static final Pattern OPTION = Pattern.compile(
            "^\\s*(\\d{1,2})\\s*[.):\\-]?\\s*(.+?)\\s*$");

    static final String[] STEP_NAMES = {
            "O/G Validity", "Bal", "Balance", "Other Balance"
    };

    static Result parse(String text) {
        Matcher balance = BALANCE.matcher(text);
        if (!balance.find()) return null;
        Matcher validity = VALIDITY.matcher(text);
        String validUntil = validity.find() ? validity.group(1).trim() : "Not shown";
        return new Result(balance.group(1) + " " + balance.group(2).toUpperCase(Locale.ROOT), validUntil);
    }

    static String optionNumber(String text, int step) {
        if (step < 0 || step >= STEP_NAMES.length) return null;
        for (String line : text.split("\\r?\\n")) {
            Matcher option = OPTION.matcher(line);
            if (option.matches() && isTarget(option.group(2), step)) {
                return option.group(1);
            }
        }
        return null;
    }

    private static boolean isTarget(String label, int step) {
        String normalized = label.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        switch (step) {
            case 0: return normalized.startsWith("OGVALID") || normalized.startsWith("OUTGOINGVALID");
            case 1: return normalized.equals("BAL") || normalized.startsWith("BALCHECK");
            case 2: return normalized.startsWith("BALANCE") && !normalized.startsWith("OTHERBALANCE");
            case 3: return normalized.startsWith("OTHERBALANCE");
            default: return false;
        }
    }

    static final class Result {
        final String balance;
        final String validity;

        Result(String balance, String validity) {
            this.balance = balance;
            this.validity = validity;
        }
    }

    private BalanceParser() {}
}
