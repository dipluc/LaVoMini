package com.example.myapplication.core.ui;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Đổi thời điểm lưu (epoch ms dạng chuỗi) thành "Vừa xong", "5 phút trước", "Hôm qua 08:30"... */
public final class TimeAgo {

    private TimeAgo() {}

    /** Trả về chuỗi tương đối; dữ liệu cũ không phải số thì giữ nguyên. */
    public static String format(String stored) {
        if (stored == null || stored.trim().isEmpty()) return "";
        long t;
        try {
            t = Long.parseLong(stored.trim());
        } catch (NumberFormatException e) {
            return stored;
        }
        return format(t, System.currentTimeMillis());
    }

    public static String format(long t, long now) {
        long diff = Math.max(0, now - t);
        long min = diff / 60000L;
        if (min < 1) return "Vừa xong";
        if (min < 60) return min + " phút trước";
        long hours = min / 60;
        if (hours < 24 && sameDay(t, now)) return hours + " giờ trước";
        String hm = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(t));
        if (isYesterday(t, now)) return "Hôm qua " + hm;
        long days = diff / 86400000L;
        if (days < 7) return Math.max(1, days) + " ngày trước";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date(t));
    }

    private static boolean sameDay(long a, long b) {
        Calendar x = Calendar.getInstance();
        x.setTimeInMillis(a);
        Calendar y = Calendar.getInstance();
        y.setTimeInMillis(b);
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR);
    }

    private static boolean isYesterday(long t, long now) {
        return sameDay(t, now - 86400000L);
    }
}
