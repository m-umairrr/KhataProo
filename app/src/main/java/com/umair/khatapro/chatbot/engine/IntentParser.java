package com.umair.khatapro.chatbot.engine;

import com.umair.khatapro.chatbot.model.ChatIntent;
import com.umair.khatapro.chatbot.model.ParsedIntent;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based multilingual intent parser (English, Roman Urdu, and Urdu script)
 * with strict read-only and SQL-injection guardrails.
 * Pure Java — zero Android dependencies, 100% unit-testable.
 */
public class IntentParser {

    private static final Pattern SQL_PATTERN = Pattern.compile(
        "(?i)\\b(select\\s+.+\\s+from|drop\\s+table|delete\\s+from|insert\\s+into|update\\s+\\w+\\s+set|alter\\s+table|union\\s+select|truncate\\s+table)\\b|;--|or\\s+1\\s*=\\s*1"
    );

    private static final Pattern WRITE_VERB_PATTERN = Pattern.compile(
        "(?i)\\b(delete|remove|erase|wipe|clear\\s+db|drop|modify|add\\s+transaction|record\\s+\\d|insert|likh\\s+do|likhdo|darj\\s+karo|mitao|hatao|jama\\s+kar\\s+do|udhaar\\s+add|udhar\\s+add)\\b|لکھ دو|حذف|مٹا"
    );

    private static final Pattern AMOUNT_WITH_NAME_WRITE = Pattern.compile(
        "(?i)^[a-z\\u0600-\\u06FF]+\\s+(ko|se|کو|سے)\\s+\\d+"
    );

    // Name extraction patterns (word-bounded so "ki" never strips "kitna" or "to" never strips "today")
    private static final Pattern BILLS_FOR_PATTERN = Pattern.compile(
        "(?i)\\b(?:bills?|ledger|khata|transactions?|history|entries|balance|udha+r|reminder?|remind)\\s+(?:(?:for|of|to|ka|ki|ke)\\s+)?([a-zA-Z\\u0600-\\u06FF][a-zA-Z\\u0600-\\u06FF\\s]{1,28})$"
    );

    private static final Pattern ROMAN_OWNER_PATTERN = Pattern.compile(
        "(?i)^([a-zA-Z\\u0600-\\u06FF]+(?:\\s+[a-zA-Z\\u0600-\\u06FF]+)?)\\s+(?:ka|ki|ke|ko|se|کا|کی|کے|کو|سے)\\b"
    );

    private static final Pattern HOW_MUCH_OWE_PATTERN = Pattern.compile(
        "(?i)how\\s+much\\s+(?:does|do)\\s+([a-zA-Z]+(?:\\s+[a-zA-Z]+)?)\\s+owe"
    );

    private static final Pattern URDU_SCRIPT = Pattern.compile("[\\u0600-\\u06FF]");

    public ParsedIntent parse(String rawQuery) {
        String raw = rawQuery != null ? rawQuery.trim() : "";
        if (raw.isEmpty()) {
            return new ParsedIntent(ChatIntent.UNKNOWN, "", "", "", "en", 0.0, false, false);
        }

        String normalized = raw.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
        String lang = detectLanguage(raw, normalized);

        // 1. Strict SQL-injection guardrail
        if (SQL_PATTERN.matcher(raw).find()) {
            return new ParsedIntent(ChatIntent.WRITE_BLOCKED, raw, normalized, "", lang, 1.0, true, true);
        }

        // 2. Strict mutation/write guardrail (never auto-write credit/debit/delete from chat)
        boolean looksLikeWrite = WRITE_VERB_PATTERN.matcher(raw).find()
            || AMOUNT_WITH_NAME_WRITE.matcher(normalized).find();
        if (looksLikeWrite && !containsAny(normalized, "how to", "kaise", "کیسے", "help", "can i")) {
            String target = extractTargetName(raw, normalized);
            return new ParsedIntent(ChatIntent.WRITE_BLOCKED, raw, normalized, target, lang, 0.96, true, false);
        }

        // 3. Extract possible customer name
        String target = extractTargetName(raw, normalized);
        // Ignore generic stopwords mistakenly extracted as names
        if (isStopwordName(target)) target = "";

        // 4. Typed read-only intent routing (ordered from most specific to broadest)
        if (containsAny(normalized, "remind", "reminder", "yaad dihani", "yaaddihani", "message", "notice", "یاد دہانی", "یاددہانی")) {
            return new ParsedIntent(ChatIntent.DRAFT_REMINDER, raw, normalized, target, lang, 0.93, false, false);
        }

        if (containsAny(normalized, "total payable", "payable", "advance", "kitna dena", "dena hai", "کتنا دینا", "واجب الادا")) {
            return new ParsedIntent(ChatIntent.TOTAL_PAYABLE, raw, normalized, "", lang, 0.94, false, false);
        }

        if (containsAny(normalized, "who owes", "most", "top debtor", "top debtors", "highest", "sab se zyada", "sabse zyada", "kis par", "kis ne", "سب سے زیادہ", "کس پر")) {
            return new ParsedIntent(ChatIntent.TOP_DEBTORS, raw, normalized, "", lang, 0.95, false, false);
        }

        if (containsAny(normalized, "overdue", "high risk", "risky", "late", "defaulter", "purana udhar", "purana udhaar", "خطرناک", "پرانا ادھار")) {
            return new ParsedIntent(ChatIntent.OVERDUE_CUSTOMERS, raw, normalized, "", lang, 0.94, false, false);
        }

        if (!target.isEmpty() && containsAny(normalized, "bill", "pending", "transaction", "history", "ledger", "khata", "entries", "statement", "بل", "کھاتہ", "تفصیل")) {
            return new ParsedIntent(ChatIntent.CUSTOMER_BILLS, raw, normalized, target, lang, 0.92, false, false);
        }

        if (!target.isEmpty() && containsAny(normalized, "owe", "balance", "udhar", "udhaar", "baki", "baqi", "kitna", "hisab", "ادھار", "باقی", "حساب", "کتنا")) {
            return new ParsedIntent(ChatIntent.CUSTOMER_BALANCE, raw, normalized, target, lang, 0.91, false, false);
        }

        if (containsAny(normalized, "today", "aaj", "cashflow", "cash flow", "earn", "kamai", "daily", "آج")) {
            return new ParsedIntent(ChatIntent.TODAY_CASHFLOW, raw, normalized, "", lang, 0.93, false, false);
        }

        if (containsAny(normalized, "monthly", "month", "mahina", "mahine", "profit", "munafa", "summary", "report", "ماہانہ", "منافع", "رپورٹ")) {
            return new ParsedIntent(ChatIntent.MONTHLY_SUMMARY, raw, normalized, "", lang, 0.92, false, false);
        }

        if (containsAny(normalized, "low stock", "stock", "inventory", "reorder", "khatam", "maal", "item", "product", "اسٹاک", "مال", "ختم")) {
            return new ParsedIntent(ChatIntent.LOW_STOCK, raw, normalized, "", lang, 0.92, false, false);
        }

        if (containsAny(normalized, "expense", "expenses", "kharcha", "rent", "electricity", "salary", "overhead", "cost", "اخراجات", "خرچہ", "کرایہ", "بجلی")) {
            return new ParsedIntent(ChatIntent.EXPENSE_SUMMARY, raw, normalized, "", lang, 0.91, false, false);
        }

        if (containsAny(normalized, "total receivable", "receivable", "total udhar", "total udhaar", "kul qabil", "kul udhar", "kul udhaar", "kitna lena", "lena hai", "all udhar", "udhar", "udhaar", "ادھار", "قابل وصول", "کتنا لینا")) {
            return new ParsedIntent(ChatIntent.TOTAL_RECEIVABLE, raw, normalized, "", lang, 0.90, false, false);
        }

        if (containsAny(normalized, "how to", "help", "backup", "sync", "offline", "voice", "ocr", "scan", "export", "pdf", "whatsapp", "model", "llm", "privacy", "security", "biometric", "madad", "kaise", "مدد", "کیسے", "بیک اپ")) {
            return new ParsedIntent(ChatIntent.FAQ_HELP, raw, normalized, "", lang, 0.85, false, false);
        }

        // Single-word customer lookup fallback (if user just types "Ali" or "Usman")
        if (!target.isEmpty()) {
            return new ParsedIntent(ChatIntent.CUSTOMER_BALANCE, raw, normalized, target, lang, 0.65, false, false);
        }

        return new ParsedIntent(ChatIntent.UNKNOWN, raw, normalized, "", lang, 0.25, false, false);
    }

    private String detectLanguage(String raw, String normalized) {
        if (URDU_SCRIPT.matcher(raw).find()) return "ur";
        if (containsAny(normalized, "aaj", "udhar", "udhaar", "kitna", "kharcha", "kamai", "munafa",
            "khata", "sabse", "sab se", "zyada", "khatam", "maal", "yaad", "kaise", "madad", "mahina", "dena", "lena")) {
            return "roman";
        }
        return "en";
    }

    private String extractTargetName(String raw, String normalized) {
        Matcher m1 = HOW_MUCH_OWE_PATTERN.matcher(raw);
        if (m1.find()) return cleanName(m1.group(1));

        Matcher m3 = ROMAN_OWNER_PATTERN.matcher(raw);
        if (m3.find()) {
            String candidate = cleanName(m3.group(1));
            if (!isStopwordName(candidate)) return candidate;
        }

        Matcher m2 = BILLS_FOR_PATTERN.matcher(raw);
        if (m2.find()) {
            String candidate = cleanName(m2.group(1));
            if (!isStopwordName(candidate)) return candidate;
        }

        // If user says "remind Ali" or "balance Ali"
        String stripped = normalized
            .replaceAll("[?.,!]", " ")
            .replaceAll("\\b(remind|reminder|payment|pending|bills?|for|of|to|total|receivable|payable|overdue|customers?|balance|khata|ledger|udhaar|udhar|today|monthly|summary|profit|expense|expenses|show|tell|me|what|is|the|who|owes|most|how|much|does|do|owe|draft|a|please|kitna|kitni|hai|ka|ki|ke|ko|se|kul|qabil|wasool|vasool|sab|zyada|kis|par|delete|remove|add|kamai|aaj|munafa|kharcha)\\b", " ")
            .replaceAll("[-]", " ")
            .replaceAll("\\d+", " ")
            .replaceAll("\\s+", " ")
            .trim();

        if (!stripped.isEmpty() && stripped.split(" ").length <= 3 && !isStopwordName(stripped)) {
            return capitalize(stripped);
        }
        return "";
    }

    private String cleanName(String s) {
        if (s == null) return "";
        String cleaned = s.replaceAll("[?.,!]", " ")
            .replaceAll("\\b(today|aaj|hai|kitna|ka|ki|ke|ko|se|pending|bill|bills|balance|udhar|udhaar|khata|payment|please|reminder|remind)\\b", " ")
            .replaceAll("\\s+", " ")
            .trim();
        return capitalize(cleaned);
    }

    private boolean isStopwordName(String s) {
        if (s == null || s.trim().length() < 2) return true;
        String l = s.trim().toLowerCase(Locale.ROOT);
        return l.equals("me") || l.equals("my") || l.equals("all") || l.equals("today")
            || l.equals("aaj") || l.equals("month") || l.equals("monthly") || l.equals("total")
            || l.equals("this") || l.equals("shop") || l.equals("customer") || l.equals("customers")
            || l.equals("payment") || l.equals("bill") || l.equals("bills") || l.equals("profit")
            || l.equals("expense") || l.equals("expenses") || l.equals("stock") || l.equals("overdue")
            || l.equals("udhar") || l.equals("udhaar") || l.equals("table") || l.equals("cashflow")
            || l.equals("top") || l.equals("help") || l.equals("hi") || l.equals("hello")
            || l.equals("salam") || l.equals("assalam") || l.equals("how") || l.equals("who")
            || l.equals("what") || l.equals("when") || l.equals("where") || l.equals("why")
            || l.equals("e") || l.equals("kul") || l.equals("wasool") || l.equals("qabil")
            || l.equals("kitna") || l.equals("kitni") || l.equals("hai");
    }

    private boolean containsAny(String text, String... keys) {
        for (String k : keys) {
            if (text.contains(k)) return true;
        }
        return false;
    }

    private String capitalize(String s) {
        if (s == null || s.trim().isEmpty()) return "";
        String[] parts = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(" ");
            if (Character.isLetter(p.charAt(0))) {
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1).toLowerCase(Locale.ROOT));
            } else {
                sb.append(p);
            }
        }
        return sb.toString();
    }
}
