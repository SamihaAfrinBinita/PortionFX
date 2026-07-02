package com.portion.models;

public class Admin extends User {

    // Hard-coded default admin
    private static final String DEFAULT_NAME = "Taohid";
    private static final String DEFAULT_PASSWORD = "12121";

    public Admin() {
        super(DEFAULT_NAME, "admin@example.com", DEFAULT_PASSWORD);
    }

    public Admin(String name, String email, String password) {
        super(name, email, password);
    }

    // Optionally, static method to get default admin
    public static Admin getDefaultAdmin() {
        return new Admin(DEFAULT_NAME, "admin@example.com", DEFAULT_PASSWORD);
    }
}
