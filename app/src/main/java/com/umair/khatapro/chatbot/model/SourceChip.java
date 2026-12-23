package com.umair.khatapro.chatbot.model;

public class SourceChip {
    public static final String TYPE_CUSTOMER = "CUSTOMER";
    public static final String TYPE_PRODUCT = "PRODUCT";
    public static final String TYPE_SUMMARY = "SUMMARY";

    public String label;
    public String type;
    public String entityId;

    public SourceChip() {}

    public SourceChip(String label, String type, String entityId) {
        this.label = label;
        this.type = type;
        this.entityId = entityId;
    }
}
