package com.umair.khatapro.chatbot.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ChatMessage {
    public static final String ROLE_USER = "USER";
    public static final String ROLE_BOT = "BOT";

    public String id;
    public String role;
    public String text;
    public String engineTag; // e.g. "Deterministic Ledger", "Local TF-IDF FAQ", "On-Device LLM"
    public long timestamp;
    public boolean isError;
    public boolean isFallback;
    public List<MetricCard> metricCards = new ArrayList<>();
    public List<SourceChip> sourceChips = new ArrayList<>();
    public List<ActionCard> actionCards = new ArrayList<>();

    public ChatMessage() {
        this.id = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
    }

    public static ChatMessage user(String text) {
        ChatMessage m = new ChatMessage();
        m.role = ROLE_USER;
        m.text = text;
        return m;
    }

    public static ChatMessage bot(String text, String engineTag) {
        ChatMessage m = new ChatMessage();
        m.role = ROLE_BOT;
        m.text = text;
        m.engineTag = engineTag;
        return m;
    }

    public boolean isUser() {
        return ROLE_USER.equals(role);
    }
}
