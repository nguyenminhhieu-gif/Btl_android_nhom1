package com.example.btl_nhom1.model;

public class Transaction {
    private int id;
    private double amount;
    private String date; // Format: YYYY-MM-DD
    private int categoryId;
    private String categoryName;
    private int walletId;
    private String walletName;
    private String note;
    private String type; // "INCOME" or "EXPENSE"

    public Transaction() {}

    public Transaction(int id, double amount, String date, int categoryId, String categoryName,
                       int walletId, String walletName, String note, String type) {
        this.id = id;
        this.amount = amount;
        this.date = date;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.walletId = walletId;
        this.walletName = walletName;
        this.note = note;
        this.type = type;
    }

    public Transaction(double amount, String date, int categoryId, int walletId, String note, String type) {
        this.amount = amount;
        this.date = date;
        this.categoryId = categoryId;
        this.walletId = walletId;
        this.note = note;
        this.type = type;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getWalletId() {
        return walletId;
    }

    public void setWalletId(int walletId) {
        this.walletId = walletId;
    }

    public String getWalletName() {
        return walletName;
    }

    public void setWalletName(String walletName) {
        this.walletName = walletName;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
