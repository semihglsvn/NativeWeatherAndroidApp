package com.example.nativeweatherapp.network;

import com.example.nativeweatherapp.models.DailyForecastModel;
import com.example.nativeweatherapp.models.HourlyForecastModel;
import com.example.nativeweatherapp.models.WeatherModel;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WeatherApiClient {
    private final OkHttpClient client = new OkHttpClient();

    public interface WeatherCallback {
        void onSuccess(WeatherModel weather);
        void onError(String error);
    }

    public void getWeather(double lat, double lon, WeatherCallback callback) {
        // Added is_day to current params for your dynamic icon logic
        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat +
                "&longitude=" + lon +
                "&current=temperature_2m,apparent_temperature,is_day,precipitation,weather_code,relative_humidity_2m,wind_speed_10m" +
                "&hourly=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,uv_index_max" +
                "&past_days=1&forecast_days=8";

        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError("Network error: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    callback.onError("API returned error code: " + response.code());
                    return;
                }

                try {
                    String responseData = response.body().string();
                    JSONObject json = new JSONObject(responseData);

                    // 1. Parse Current Data
                    JSONObject current = json.getJSONObject("current");
                    double currentTemp = current.getDouble("temperature_2m");
                    double feelsLike = current.getDouble("apparent_temperature");
                    boolean isDay = current.getInt("is_day") == 1; // 1 is day, 0 is night
                    double precipitation = current.getDouble("precipitation");
                    int humidity = current.getInt("relative_humidity_2m");
                    double windSpeed = current.getDouble("wind_speed_10m");
                    int currentCode = current.getInt("weather_code");

                    // 2. Parse Daily Data
                    JSONObject daily = json.getJSONObject("daily");
                    JSONArray dailyTime = daily.getJSONArray("time");
                    JSONArray maxTempArray = daily.getJSONArray("temperature_2m_max");
                    JSONArray minTempArray = daily.getJSONArray("temperature_2m_min");
                    JSONArray dailyCodeArray = daily.getJSONArray("weather_code");
                    JSONArray uvArray = daily.getJSONArray("uv_index_max");

                    double yesterdayTemp = maxTempArray.getDouble(0);
                    double todayUv = uvArray.getDouble(1);

                    List<DailyForecastModel> weeklyForecast = new ArrayList<>();
                    for (int i = 2; i < dailyTime.length(); i++) {
                        weeklyForecast.add(new DailyForecastModel(
                                dailyTime.getString(i), maxTempArray.getDouble(i),
                                minTempArray.getDouble(i), dailyCodeArray.getInt(i)
                        ));
                    }

                    // 3. Parse Hourly Data (Next 24 hours)
                    JSONObject hourly = json.getJSONObject("hourly");
                    JSONArray hourlyTime = hourly.getJSONArray("time");
                    JSONArray hourlyTemp = hourly.getJSONArray("temperature_2m");
                    JSONArray hourlyCode = hourly.getJSONArray("weather_code");

                    List<HourlyForecastModel> hourlyForecast = new ArrayList<>();
                    for (int i = 0; i < 24; i++) {
                        hourlyForecast.add(new HourlyForecastModel(
                                hourlyTime.getString(i), hourlyTemp.getDouble(i), hourlyCode.getInt(i)
                        ));
                    }

                    // 4. Package everything up (Make sure your WeatherModel constructor matches this order!)
                    WeatherModel weather = new WeatherModel(
                            currentTemp, feelsLike, yesterdayTemp, precipitation, humidity,
                            windSpeed, todayUv, currentCode, isDay, hourlyForecast, weeklyForecast
                    );

                    callback.onSuccess(weather);

                } catch (Exception e) {
                    callback.onError("Failed to parse weather data: " + e.getMessage());
                }
            }
        });
    }
}