package com.umair.khatapro.chatbot.security;

import java.util.regex.Pattern;

/**
 * Masks sensitive customer/financial identifiers before writing logs or exporting
 * chat transcripts outside the device.
 */
public final class PrivacyRedactor {

    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?\\d{1,3}[\\s-]?)?\\b0?3\\d{2}[\\s-]?\\d{7}\\b");
    private static final Pattern CNIC_PATTERN = Pattern.compile("\\b\\d{5}-?\\d{7}-?\\d\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern MONEY_PATTERN = Pattern.compile("(?i)(rs\\.?|pkr)\\s*[-]?[\\d,]+(?:\\.\\d+)?");

    private PrivacyRedactor() {}

    /** Redacts phone numbers, CNICs, and emails (keeps ledger figures readable in local UI). */
    public static String redactPii(String input) {
        if (input == null) return "";
        String out = PHONE_PATTERN.matcher(input).replaceAll("[PHONE_REDACTED]");
        out = CNIC_PATTERN.matcher(out).replaceAll("[CNIC_REDACTED]");
        out = EMAIL_PATTERN.matcher(out).replaceAll("[EMAIL_REDACTED]");
        return out;
    }

    /** Full redaction for diagnostic logs/exports including monetary figures. */
    public static String redactForExport(String input) {
        if (input == null) return "";
        String out = redactPii(input);
        out = MONEY_PATTERN.matcher(out).replaceAll("$1 [AMOUNT_REDACTED]");
        return out;
    }

    /** Masks a phone number while keeping the last 4 digits recognizable. */
    public static String maskPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) return "No phone";
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() < 4) return "****";
        return "****-" + digits.substring(digits.length() - 4);
    }
}
