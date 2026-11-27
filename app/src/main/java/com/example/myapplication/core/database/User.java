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
    public String username;
    public String passwordHash;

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

    public User(int id, String role, String name, String phone, String email,
                String defaultAddress, int walletBalance, double rating, int totalOrders,
                String username, String passwordHash) {
        this(id, role, name, phone, email, defaultAddress, walletBalance, rating, totalOrders);
        this.username = username;
        this.passwordHash = passwordHash;
    }
}
