package com.example.myapplication.core.database;

public class NotificationItem {
    public int id;
    public int userId;
    public String title;
    public String content;
    public String type; // ORDER, PROMO, SYSTEM
    public boolean isRead;
    public String createdAt;

    public NotificationItem() {}

    public NotificationItem(int id, int userId, String title, String content,
                            String type, boolean isRead, String createdAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.content = content;
        this.type = type;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }
}
