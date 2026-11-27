package com.example.myapplication.core.database;

import java.util.ArrayList;
import java.util.List;

/**
 * Bản ghi đánh giá dịch vụ (từ bảng reviews): chấm sao cả Shop và Shipper,
 * kèm thẻ điểm thích, nhận xét, ảnh đính kèm và phản hồi của cửa hàng.
 */
public class Review {
    public int id;
    public int orderId;
    public String orderCode;
    public int userId;
    public String customerName;
    public String shopName;
    public String shipperName;
    public int shopStars;
    public int shipperStars;
    public String tags;
    public String comment;
    public int photoCount;
    public String photoUris;
    public String shopReply;
    public String shopReplyAt;
    public String createdAt;
    public String serviceSummary;

    public Review() {}

    public List<String> getPhotoUriList() {
        List<String> list = new ArrayList<>();
        if (photoUris == null || photoUris.trim().isEmpty()) return list;
        for (String part : photoUris.split("\\|")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) list.add(trimmed);
        }
        return list;
    }

    public boolean hasShopReply() {
        return shopReply != null && !shopReply.trim().isEmpty();
    }

    public static String starsText(int stars) {
        int clamped = Math.max(0, Math.min(5, stars));
        StringBuilder sb = new StringBuilder(5);
        for (int i = 0; i < 5; i++) {
            sb.append(i < clamped ? '★' : '☆');
        }
        return sb.toString();
    }
}
