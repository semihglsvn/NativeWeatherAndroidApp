package com.example.nativeweatherapp.models;

import java.io.Serializable;

public class DailyForecastModel implements Serializable {
    private String date;
    private double maxTemp;
    private double minTemp;
    private int weatherCode;
    private int rainChance;
    private double rainAmount;
    private double uvIndex;
    private double windSpeed;
    private String sunrise;
    private String sunset;

    public DailyForecastModel(String date, double maxTemp, double minTemp, int weatherCode,
                              int rainChance, double rainAmount, double uvIndex, double windSpeed,
                              String sunrise, String sunset) {
        this.date = date;
        this.maxTemp = maxTemp;
        this.minTemp = minTemp;
        this.weatherCode = weatherCode;
        this.rainChance = rainChance;
        this.rainAmount = rainAmount;
        this.uvIndex = uvIndex;
        this.windSpeed = windSpeed;
        this.sunrise = sunrise;
        this.sunset = sunset;
    }

    public String getDate() { return date; }
    public double getMaxTemp() { return maxTemp; }
    public double getMinTemp() { return minTemp; }
    public int getWeatherCode() { return weatherCode; }
    public int getRainChance() { return rainChance; }
    public double getRainAmount() { return rainAmount; }
    public double getUvIndex() { return uvIndex; }
    public double getWindSpeed() { return windSpeed; }
    public String getSunrise() { return sunrise; }
    public String getSunset() { return sunset; }
}