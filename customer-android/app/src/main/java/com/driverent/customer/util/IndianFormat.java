package com.driverent.customer.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * India regional formatting helper:
 * - Indian Rupee (₹) with Indian numbering (₹1,000, ₹10,000, ₹1,00,000)
 * - Dates in DD/MM/YYYY (Asia/Kolkata)
 * - +91 phone & 6-digit Indian PIN helpers
 */
public final class IndianFormat {
    public static final TimeZone IST = TimeZone.getTimeZone("Asia/Kolkata");
    public static final Locale EN_IN = new Locale("en", "IN");

    private IndianFormat() {}

    public static String inr(double amount) {
        boolean negative = amount < 0;
        double abs = Math.abs(amount);
        long whole = Math.round(abs * 100.0) / 100;
        long paise = Math.round((abs - whole) * 100.0);
        if (paise == 100) {
            whole += 1;
            paise = 0;
        }
        String grouped = groupIndian(whole);
        String out = paise > 0
                ? String.format(EN_IN, "₹%s.%02d", grouped, paise)
                : String.format(EN_IN, "₹%s", grouped);
        return negative ? "-" + out : out;
    }

    private static String groupIndian(long value) {
        String s = Long.toString(value);
        if (s.length() <= 3) return s;
        String lastThree = s.substring(s.length() - 3);
        String rest = s.substring(0, s.length() - 3);
        StringBuilder sb = new StringBuilder();
        while (rest.length() > 2) {
            sb.insert(0, "," + rest.substring(rest.length() - 2));
            rest = rest.substring(0, rest.length() - 2);
        }
        sb.insert(0, rest);
        return sb.append(",").append(lastThree).toString();
    }

    public static String date(long epochMs) {
        if (epochMs <= 0) return "—";
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", EN_IN);
        sdf.setTimeZone(IST);
        return sdf.format(new Date(epochMs));
    }

    public static String dateTime(long epochMs) {
        if (epochMs <= 0) return "—";
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", EN_IN);
        sdf.setTimeZone(IST);
        return sdf.format(new Date(epochMs)) + " IST";
    }

    public static boolean isValidPinCode(String pin) {
        return pin != null && pin.trim().matches("^[1-9][0-9]{5}$");
    }
}
