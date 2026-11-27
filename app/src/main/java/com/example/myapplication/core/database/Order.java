package com.example.myapplication.core.database;

public class Order {
    public int id;
    public String orderCode;
    public int userId;
    public int shopId;
    public String shopName;
    public String serviceType;
    public double weightKg;
    public String status; // RUNNING, COMPLETED, CANCELLED
    public String statusLabel; // Đang giặt, Đang giao trả, Đã hoàn thành
    public String pickupAddress;
    public String deliveryAddress;
    public int totalPrice;
    public int deliveryFee;
    public String paymentMethod;
    public String paymentStatus; // PAID, UNPAID
    /** Id tài khoản shipper được gán (0 nếu chưa gán). Khớp chuyến theo id, không theo tên. */
    public int shipperId;
    public String shipperName;
    public String shipperPhone;
    public String shipperVehicle;
    public String createdAt;
    public String estimatedDelivery;
    /** Bước xử lý theo OrderFlow (NEW, ACCEPTED, ... DONE). */
    public String stage;

    public Order() {}

    public Order(int id, String orderCode, int userId, int shopId, String shopName,
                 String serviceType, double weightKg, String status, String statusLabel,
                 String pickupAddress, String deliveryAddress, int totalPrice, int deliveryFee,
                 String paymentMethod, String paymentStatus, String shipperName,
                 String shipperPhone, String shipperVehicle, String createdAt, String estimatedDelivery) {
        this.id = id;
        this.orderCode = orderCode;
        this.userId = userId;
        this.shopId = shopId;
        this.shopName = shopName;
        this.serviceType = serviceType;
        this.weightKg = weightKg;
        this.status = status;
        this.statusLabel = statusLabel;
        this.pickupAddress = pickupAddress;
        this.deliveryAddress = deliveryAddress;
        this.totalPrice = totalPrice;
        this.deliveryFee = deliveryFee;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.shipperName = shipperName;
        this.shipperPhone = shipperPhone;
        this.shipperVehicle = shipperVehicle;
        this.createdAt = createdAt;
        this.estimatedDelivery = estimatedDelivery;
    }
}
