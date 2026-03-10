package com.example.nativeweatherapp.models;

import java.util.List;

public class WeatherModel {
    // Current Stats
    private double currentTemp;
    private double feelsLikeTemp;
    private double yesterdayTemp;
    private double rainVolumeMm;
    private int humidityPercent;
    private double windSpeed;
    private double uvIndex;
    private int weatherConditionCode;
    private boolean isDay;

    // Sun Stats
    private String sunriseTime;
    private String sunsetTime;

    // Forecasts
    private List<HourlyForecastModel> hourlyForecast;
    private List<DailyForecastModel> weeklyForecast;

    // The Giant Constructor
    public WeatherModel(double currentTemp, double feelsLikeTemp, double yesterdayTemp,
                        double rainVolumeMm, int humidityPercent, double windSpeed,
                        double uvIndex, int weatherConditionCode, boolean isDay,
                        String sunriseTime, String sunsetTime,
                        List<HourlyForecastModel> hourlyForecast,
                        List<DailyForecastModel> weeklyForecast) {
        this.currentTemp = currentTemp;
        this.feelsLikeTemp = feelsLikeTemp;
        this.yesterdayTemp = yesterdayTemp;
        this.rainVolumeMm = rainVolumeMm;
        this.humidityPercent = humidityPercent;
        this.windSpeed = windSpeed;
        this.uvIndex = uvIndex;
        this.weatherConditionCode = weatherConditionCode;
        this.isDay = isDay;
        this.sunriseTime = sunriseTime;
        this.sunsetTime = sunsetTime;
        this.hourlyForecast = hourlyForecast;
        this.weeklyForecast = weeklyForecast;
    }

    // Getters
    public double getCurrentTemp() { return currentTemp; }
    public double getFeelsLikeTemp() { return feelsLikeTemp; }
    public double getYesterdayTemp() { return yesterdayTemp; }
    public double getRainVolumeMm() { return rainVolumeMm; }
    public int getHumidityPercent() { return humidityPercent; }
    public double getWindSpeed() { return windSpeed; }
    public double getUvIndex() { return uvIndex; }
    public int getWeatherConditionCode() { return weatherConditionCode; }
    public boolean getIsDay() { return isDay; }
    public String getSunriseTime() { return sunriseTime; }
    public String getSunsetTime() { return sunsetTime; }
    public List<HourlyForecastModel> getHourlyForecast() { return hourlyForecast; }
    public List<DailyForecastModel> getWeeklyForecast() { return weeklyForecast; }
}