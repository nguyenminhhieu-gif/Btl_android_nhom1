package com.example.btl_nhom1.model;

public class Wallet {
    private int id;
    private String name;
    private double balance;
    private String icon;

    public Wallet() {}

    public Wallet(int id, String name, double balance, String icon) {
        this.id = id;
        this.name = name;
        this.balance = balance;
        this.icon = icon;
    }

    public Wallet(String name, double balance, String icon) {
        this.name = name;
        this.balance = balance;
        this.icon = icon;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}
