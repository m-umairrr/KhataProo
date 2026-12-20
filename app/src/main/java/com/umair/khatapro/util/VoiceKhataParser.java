package com.umair.khatapro.util;

import com.umair.khatapro.data.model.TransactionEntry;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VoiceKhataParser {

    public static class ParsedResult {
        public String customerName = "";
        public double amount = 0;
        public String type = TransactionEntry.TYPE_UDHAAR;
        public String note = "";
        public String rawTranscript = "";
        public boolean isConfident = false;
    }

    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:,\\d{3})*(?:\\.\\d+)?)");

    public static ParsedResult parse(String transcript) {
        ParsedResult result = new ParsedResult();
        if (transcript == null || transcript.trim().isEmpty()) return result;

        result.rawTranscript = transcript.trim();
        String lower = result.rawTranscript.toLowerCase(Locale.ROOT);

        // 1. Extract amount
        Matcher numMatcher = NUMBER_PATTERN.matcher(lower);
        if (numMatcher.find()) {
            String rawNum = numMatcher.group(1).replace(",", "");
            try {
                result.amount = Double.parseDouble(rawNum);
            } catch (NumberFormatException ignored) {}
        }

        // 2. Determine Udhaar vs Payment (supports English, Roman Urdu, and Urdu script)
        boolean isPayment = containsAny(lower,
            "wapis", "wapas", "diya", "diye", "paid", "payment", "received", "receive",
            "gave", "vasool", "wasool", "jama", "mila", "mile", "recover",
            "وصول", "واپس", "جمع", "ادا", "ملے", "دیا");
        boolean isUdhaar = containsAny(lower,
            "udhaar", "udhar", "credit", "khata", "baqi", "baki", "likh", "debit", "bill", "took", "owe",
            "ادھار", "کھاتہ", "باقی", "لکھ");

        if (isPayment && !isUdhaar) {
            result.type = TransactionEntry.TYPE_PAYMENT;
        } else if (isPayment && lower.contains("se ")) {
            result.type = TransactionEntry.TYPE_PAYMENT;
        } else {
            result.type = TransactionEntry.TYPE_UDHAAR;
        }

        // 3. Extract customer name
        String nameCandidate = "";
        // Pattern: "Ali ko 500..." or "Ahmed se 1000..."
        Pattern romanName = Pattern.compile("^([a-zA-Z\\u0600-\\u06FF]+(?:\\s+[a-zA-Z\\u0600-\\u06FF]+){0,1})\\s+(?:ko|se|ka|ki|ne|gave|paid|took|کو|سے|نے)\\b", Pattern.CASE_INSENSITIVE);
        Matcher m = romanName.matcher(result.rawTranscript);
        if (m.find()) {
            nameCandidate = m.group(1).trim();
        } else {
            // Fallback: strip keywords and numbers
            String cleaned = lower
                .replaceAll("\\d+(?:,\\d{3})*(?:\\.\\d+)?", "")
                .replaceAll("\\b(ko|se|ka|ki|ke|ne|rupay|rupees|rs|pkr|udhaar|udhar|likh|do|de|wapis|wapas|mile|mila|jama|wasool|vasool|paid|gave|took|payment|credit|for|to|from|add|write|karo)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();
            String[] tokens = cleaned.split(" ");
            if (tokens.length > 0 && tokens[0].length() >= 2) {
                nameCandidate = tokens[0];
                if (tokens.length > 1 && tokens[1].length() >= 2) {
                    nameCandidate += " " + tokens[1];
                }
            }
        }

        result.customerName = capitalize(nameCandidate);
        result.note = "Voice: \"" + result.rawTranscript + "\"";
        result.isConfident = !result.customerName.isEmpty() && result.amount > 0;
        return result;
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private static String capitalize(String s) {
        if (s == null || s.trim().isEmpty()) return "";
        String[] parts = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(" ");
            if (Character.isLetter(p.charAt(0))) {
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
            } else {
                sb.append(p);
            }
        }
        return sb.toString();
    }
}
