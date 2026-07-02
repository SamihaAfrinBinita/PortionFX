package com.portion.network;

public class Request {
    private int requestId;
    private String itemName;
    private String quantity;
    private String donorName;
    private String donorLocation;
    private String pickupDate;
    private String pickupTime;

    public Request(int requestId, String itemName, String quantity, String donorName,
                   String donorLocation, String pickupDate, String pickupTime) {
        this.requestId = requestId;
        this.itemName = itemName;
        this.quantity = quantity;
        this.donorName = donorName;
        this.donorLocation = donorLocation;
        this.pickupDate = pickupDate;
        this.pickupTime = pickupTime;
    }

    // ===== Getters =====
    public int getRequestId() { return requestId; }
    public String getItemName() { return itemName; }
    public String getQuantity() { return quantity; }
    public String getDonorName() { return donorName; }
    public String getDonorLocation() { return donorLocation; }
    public String getPickupDate() { return pickupDate; }
    public String getPickupTime() { return pickupTime; }
}
