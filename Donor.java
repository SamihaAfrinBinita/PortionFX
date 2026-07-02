package com.portion.models;

public class Donor {
    private String name;
    private String email;
    private String phone;
    private double donationAmount;

    public Donor(String name, String email, String phone, double donationAmount) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.donationAmount = donationAmount;
    }

    // Getters
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public double getDonationAmount() { return donationAmount; }
}
