package com.example.myapplication.core.session;

import java.text.Normalizer;
import java.util.Locale;

/** Validated operating policy; independent of Android for unit testing. */
public final class OperatingConfig {
    public int baseFee = 15000;
    public int baseKm = 3;
    public int extraKmFee = 4000;
    public int commissionPercent = 12;
    public int shipperPercent = 80;
    public String areas = "";
    public String slots = "08-10,10-12,14-16,18-20";

    public void validate() {
        if (baseFee < 0 || baseFee > 10000000 || extraKmFee < 0 || extraKmFee > 1000000)
            throw new IllegalArgumentException("Phí phải không âm và trong giới hạn cho phép.");
        if (baseKm < 1 || baseKm > 100) throw new IllegalArgumentException("Cự ly cơ bản phải từ 1 đến 100 km.");
        if (commissionPercent < 0 || commissionPercent > 100 || shipperPercent < 0 || shipperPercent > 100)
            throw new IllegalArgumentException("Tỷ lệ phải từ 0 đến 100%.");
        if (areas.length() > 500) throw new IllegalArgumentException("Danh sách khu vực quá dài.");
        parseSlots();
    }

    public int[][] parseSlots() {
        String[] parts = slots.replace('–', '-').replace('·', ',').split(",", -1);
        if (parts.length != 4) throw new IllegalArgumentException("Nhập 4 khung giờ, ví dụ 08-10,10-12,14-16,18-20.");
        int[][] result = new int[4][2];
        int last = 0;
        for (int i = 0; i < 4; i++) {
            String[] pair = parts[i].trim().split("-");
            try {
                if (pair.length != 2) throw new NumberFormatException();
                int start = Integer.parseInt(pair[0].trim()), end = Integer.parseInt(pair[1].trim());
                if (start < last || start < 0 || end > 24 || end <= start) throw new NumberFormatException();
                result[i][0] = start;
                result[i][1] = end;
                last = end;
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Khung giờ phải tăng dần, không chồng nhau, từ 00 đến 24.");
            }
        }
        return result;
    }

    public int fee(double distanceKm) {
        if (!Double.isFinite(distanceKm) || distanceKm < 0) throw new IllegalArgumentException("Chưa có cự ly hợp lệ.");
        return Math.toIntExact(baseFee + (long) Math.ceil(Math.max(0, distanceKm - baseKm)) * extraKmFee);
    }

    public boolean serves(String address) {
        if (areas.trim().isEmpty()) return true;
        String normalized = normalize(address);
        for (String area : areas.replace('·', ',').split(",")) {
            String key = normalize(area);
            if (!key.isEmpty() && normalized.contains(key)) return true;
        }
        return false;
    }

    private static String normalize(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replace('đ', 'd').trim();
    }

    public String slotLabel(int index) {
        int[] p = parseSlots()[index];
        return String.format(Locale.US, "%02d:00–%02d:00", p[0], p[1]);
    }
}
