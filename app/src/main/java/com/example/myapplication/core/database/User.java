package com.example.myapplication.core.database;

public class User {
    public int id;
    public String role;
    public String name;
    public String phone;
    public String email;
    public String defaultAddress;
    public int walletBalance;
    public double rating;
    public int totalOrders;

    public User() {}

    public User(int id, String role, String name, String phone, String email,
                String defaultAddress, int walletBalance, double rating, int totalOrders) {
        this.id = id;
        this.role = role;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.defaultAddress = defaultAddress;
        this.walletBalance = walletBalance;
        this.rating = rating;
        this.totalOrders = totalOrders;
    }
}
