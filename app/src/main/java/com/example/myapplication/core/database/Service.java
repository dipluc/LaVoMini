package com.example.myapplication.core.database;

/** Một dịch vụ trong bảng giá của tiệm. */
public class Service {
    public int id;
    public String name;
    public String description;
    public int price;
    public String unit;
    public String iconName;

    public Service(int id, String name, String description, int price, String unit, String iconName) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.unit = unit;
        this.iconName = iconName;
    }
}
