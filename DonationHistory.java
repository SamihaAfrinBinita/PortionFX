package com.portion.models;

public class DonationHistory {
    private String item;
    private String quantity;
    private String date;
    private String status;

    public DonationHistory(String item, String quantity, String date, String status) {
        this.item = item;
        this.quantity = quantity;
        this.date = date;
        this.status = status;
    }

    public DonationHistory(String category, String itemName, String quantity, String description, String address, String pickupTime, String s, String status) {
    }

    public String getItem() { return item; }
    public String getQuantity() { return quantity; }
    public String getDate() { return date; }
    public String getStatus() { return status; }
}
