package com.portion.models;

public class Volunteer extends User {
    private String phone;
    private String address;
    private String availability;
    public Volunteer() {
        super();
    }

    public Volunteer(String name, String email, String password,
                     String phone, String address, String availability) {
        super(name, email, password);
        this.phone = phone;
        this.address = address;
        this.availability = availability;
    }


    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }
}
