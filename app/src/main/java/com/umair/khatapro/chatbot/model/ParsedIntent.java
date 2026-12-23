package com.umair.khatapro.chatbot.model;

public class ParsedIntent {
    public final ChatIntent intent;
    public final String rawQuery;
    public final String normalizedQuery;
    public final String targetName;
    public final String language; // "en", "roman", "ur"
    public final double confidence;
    public final boolean writeAttempt;
    public final boolean sqlAttempt;

    public ParsedIntent(ChatIntent intent, String rawQuery, String normalizedQuery,
                        String targetName, String language, double confidence,
                        boolean writeAttempt, boolean sqlAttempt) {
        this.intent = intent;
        this.rawQuery = rawQuery != null ? rawQuery : "";
        this.normalizedQuery = normalizedQuery != null ? normalizedQuery : "";
        this.targetName = targetName != null ? targetName : "";
        this.language = language != null ? language : "en";
        this.confidence = confidence;
        this.writeAttempt = writeAttempt;
        this.sqlAttempt = sqlAttempt;
    }
}
