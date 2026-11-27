package com.example.myapplication.core.database;

/**
 * Mô hình dữ liệu cho tin nhắn hỗ trợ / sự cố / khiếu nại gửi từ mọi vai trò (plan) tới Admin.
 */
public class SupportTicket {

    public static final String STATUS_NEW = "NEW";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_RESOLVED = "RESOLVED";

    public int id;
    public String ticketCode;
    public int userId;
    public String senderRole;   // CUSTOMER, SHIPPER, SHOP, STAFF, AUTH
    public String senderName;
    public String senderPhone;
    public String orderCode;
    public String category;     // Hỗ trợ, Khiếu nại, Sự cố chuyến, Sự cố cửa hàng, Tài khoản
    public String title;
    public String content;
    public String status;       // NEW, IN_PROGRESS, RESOLVED
    public String adminReply;
    public String createdAt;
    public String updatedAt;

    public SupportTicket() {}

    public SupportTicket(int id, String ticketCode, int userId, String senderRole,
                         String senderName, String senderPhone, String orderCode,
                         String category, String title, String content,
                         String status, String adminReply, String createdAt, String updatedAt) {
        this.id = id;
        this.ticketCode = ticketCode;
        this.userId = userId;
        this.senderRole = senderRole;
        this.senderName = senderName;
        this.senderPhone = senderPhone;
        this.orderCode = orderCode;
        this.category = category;
        this.title = title;
        this.content = content;
        this.status = status;
        this.adminReply = adminReply;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getRoleLabel() {
        return roleLabelOf(senderRole);
    }

    public static String roleLabelOf(String role) {
        if (role == null) return "Khách hàng";
        switch (role.toUpperCase()) {
            case "SHIPPER":
                return "Shipper";
            case "SHOP":
                return "Chủ tiệm";
            case "STAFF":
                return "Nhân viên";
            case "AUTH":
                return "Tài khoản / Khách";
            case "ADMIN":
                return "Admin";
            case "CUSTOMER":
            default:
                return "Khách hàng";
        }
    }

    public String getStatusLabel() {
        return statusLabelOf(status);
    }

    public static String statusLabelOf(String status) {
        if (status == null) return "MỚI";
        switch (status.toUpperCase()) {
            case STATUS_IN_PROGRESS:
                return "ĐANG XỬ LÝ";
            case STATUS_RESOLVED:
                return "ĐÃ ĐÓNG";
            case STATUS_NEW:
            default:
                return "MỚI";
        }
    }
}
