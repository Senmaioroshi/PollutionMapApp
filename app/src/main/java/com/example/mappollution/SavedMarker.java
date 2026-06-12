package com.example.mappollution;

public class SavedMarker {

    private int id;
    private String title;
    private double latitude;
    private double longitude;
    private String createdAt;

    public SavedMarker(int id, String title, double latitude, double longitude, String createdAt) {
        this.id = id;
        this.title = title;
        this.latitude = latitude;
        this.longitude = longitude;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}