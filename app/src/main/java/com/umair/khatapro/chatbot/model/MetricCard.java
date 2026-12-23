package com.umair.khatapro.chatbot.model;

public class MetricCard {
    public static final String TONE_NEUTRAL = "NEUTRAL";
    public static final String TONE_POSITIVE = "POSITIVE";
    public static final String TONE_DANGER = "DANGER";
    public static final String TONE_WARNING = "WARNING";
    public static final String TONE_INFO = "INFO";

    public String label;
    public String value;
    public String subtitle;
    public String tone;

    public MetricCard() {}

    public MetricCard(String label, String value, String subtitle, String tone) {
        this.label = label;
        this.value = value;
        this.subtitle = subtitle;
        this.tone = tone != null ? tone : TONE_NEUTRAL;
    }
}
