package com.example.myapplication.core.database;

public class Shop {
    public int id;
    public String name;
    public String address;
    public String phone;
    public double rating;
    public int reviewCount;
    public int pricePerKg;
    public double distanceKm;
    public String status;
    public double latitude;
    public double longitude;
    public String servicesList;

    public Shop() {}

    public Shop(int id, String name, String address, String phone, double rating,
                int reviewCount, int pricePerKg, double distanceKm, String status,
                double latitude, double longitude, String servicesList) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.pricePerKg = pricePerKg;
        this.distanceKm = distanceKm;
        this.status = status;
        this.latitude = latitude;
        this.longitude = longitude;
        this.servicesList = servicesList;
    }
}
