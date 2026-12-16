package com.example.btl_nhom1.model;

public class Budget {
    private int id;
    private int categoryId;
    private String categoryName;
    private double limitAmount;
    private double usedAmount;
    private String monthYear; // MM/YYYY

    public Budget() {}

    public Budget(int id, int categoryId, String categoryName, double limitAmount, double usedAmount, String monthYear) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.limitAmount = limitAmount;
        this.usedAmount = usedAmount;
        this.monthYear = monthYear;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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

    public double getLimitAmount() {
        return limitAmount;
    }

    public void setLimitAmount(double limitAmount) {
        this.limitAmount = limitAmount;
    }

    public double getUsedAmount() {
        return usedAmount;
    }

    public void setUsedAmount(double usedAmount) {
        this.usedAmount = usedAmount;
    }

    public String getMonthYear() {
        return monthYear;
    }

    public void setMonthYear(String monthYear) {
        this.monthYear = monthYear;
    }

    public int getProgressPercentage() {
        if (limitAmount <= 0) return 0;
        return (int) Math.min(100, (usedAmount / limitAmount) * 100);
    }
}
