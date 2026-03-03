package com.example.nativeweatherapp.models;

public class DailyForecastModel {
    private String date;
    private double maxTemp;
    private double minTemp;
    private int weatherCode;

    public DailyForecastModel(String date, double maxTemp, double minTemp, int weatherCode) {
        this.date = date;
        this.maxTemp = maxTemp;
        this.minTemp = minTemp;
        this.weatherCode = weatherCode;
    }

    public String getDate() { return date; }
    public double getMaxTemp() { return maxTemp; }
    public double getMinTemp() { return minTemp; }
    public int getWeatherCode() { return weatherCode; }
}