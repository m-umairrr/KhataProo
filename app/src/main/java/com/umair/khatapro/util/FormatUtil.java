package com.umair.khatapro.util;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormatUtil {
    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##0");
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private static final SimpleDateFormat DATE_TIME_FMT = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());

    public static String money(String currency, double amount) {
        String c = (currency == null || currency.isEmpty()) ? "Rs." : currency;
        if (amount < 0) {
            return "-" + c + " " + MONEY_FMT.format(Math.abs(Math.round(amount)));
        }
        return c + " " + MONEY_FMT.format(Math.round(amount));
    }

    public static String moneyPlain(double amount) {
        return MONEY_FMT.format(Math.round(amount));
    }

    public static String date(long ts) {
        if (ts <= 0) return "—";
        return DATE_FMT.format(new Date(ts));
    }

    public static String dateTime(long ts) {
        if (ts <= 0) return "Never";
        return DATE_TIME_FMT.format(new Date(ts));
    }

    public static String relativeTime(long ts) {
        if (ts <= 0) return "Never synced";
        long diff = System.currentTimeMillis() - ts;
        if (diff < 60_000L) return "Just now";
        if (diff < 3600_000L) return (diff / 60_000L) + "m ago";
        if (diff < 86400_000L) return (diff / 3600_000L) + "h ago";
        return (diff / 86400_000L) + "d ago";
    }
}
