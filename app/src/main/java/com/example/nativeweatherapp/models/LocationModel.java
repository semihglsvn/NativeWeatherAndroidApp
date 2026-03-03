package com.example.nativeweatherapp.models;

public class LocationModel {
    private String cityName;
    private double latitude;
    private double longitude;

    public LocationModel(String cityName, double latitude, double longitude){
        this.cityName = cityName;
        this.latitude = latitude;
        this.longitude = longitude;
    }
    public String getCityName() {
        return cityName;
    }
    public double getLongitude() {
        return longitude;
    }
    public double getLatitude() {
        return latitude;
    }
}
