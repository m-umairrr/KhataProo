package com.umair.khatapro.chatbot.model;

public class ActionCard {
    public static final String TYPE_OPEN_LEDGER = "OPEN_LEDGER";
    public static final String TYPE_DRAFT_REMINDER = "DRAFT_REMINDER";
    public static final String TYPE_OPEN_INVENTORY = "OPEN_INVENTORY";
    public static final String TYPE_OPEN_ADD_TX = "OPEN_ADD_TX";
    public static final String TYPE_OPEN_EXPENSES = "OPEN_EXPENSES";
    public static final String TYPE_DISAMBIGUATE = "DISAMBIGUATE";

    public String type;
    public String title;
    public String subtitle;
    public String buttonLabel;
    public String entityId;
    public String entityName;
    public String phone;
    public String draftMessage;
    public String suggestedQuery;

    public ActionCard() {}

    public ActionCard(String type, String title, String subtitle, String buttonLabel) {
        this.type = type;
        this.title = title;
        this.subtitle = subtitle;
        this.buttonLabel = buttonLabel;
    }
}
