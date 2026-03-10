package com.example.nativeweatherapp.models;

public class HourlyForecastModel {
    private String time;
    private double temperature;
    private int weatherCode;
    private int precipitationProbability; // NEW: Holds the % chance of rain

    public HourlyForecastModel(String time, double temperature, int weatherCode, int precipitationProbability) {
        this.time = time;
        this.temperature = temperature;
        this.weatherCode = weatherCode;
        this.precipitationProbability = precipitationProbability;
    }

    public String getTime() { return time; }
    public double getTemperature() { return temperature; }
    public int getWeatherCode() { return weatherCode; }
    public int getPrecipitationProbability() { return precipitationProbability; } // New Getter
}