package com.example.nativeweatherapp.network;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.nativeweatherapp.models.DailyForecastModel;
import com.example.nativeweatherapp.models.HourlyForecastModel;
import com.example.nativeweatherapp.models.WeatherModel;

import org.json.JSONArray;
import org.json.JSONException;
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
    private final Context context;

    public WeatherApiClient(Context context) {
        this.context = context;
    }

    public interface WeatherCallback {
        void onSuccess(WeatherModel weather, boolean isOffline);
        void onError(String error);
    }

    public void getWeather(double lat, double lon, WeatherCallback callback) {
        // Added wind_speed_10m_max to the daily parameters
        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat +
                "&longitude=" + lon +
                "&current=temperature_2m,apparent_temperature,is_day,precipitation,weather_code,relative_humidity_2m,wind_speed_10m" +
                "&hourly=temperature_2m,precipitation_probability,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max,precipitation_sum,wind_speed_10m_max" +
                "&past_days=1&forecast_days=8&timezone=auto";

        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                attemptOfflineLoad(callback);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful() || response.body() == null) {
                    attemptOfflineLoad(callback);
                    return;
                }
                try {
                    String jsonString = response.body().string();
                    SharedPreferences prefs = context.getSharedPreferences("WeatherAppPrefs", Context.MODE_PRIVATE);
                    prefs.edit().putString("OFFLINE_JSON", jsonString).apply();

                    WeatherModel weather = parseJsonToWeatherModel(jsonString);
                    callback.onSuccess(weather, false);
                } catch (JSONException e) {
                    callback.onError("Failed to parse weather data");
                }
            }
        });
    }

    private void attemptOfflineLoad(WeatherCallback callback) {
        SharedPreferences prefs = context.getSharedPreferences("WeatherAppPrefs", Context.MODE_PRIVATE);
        String savedJson = prefs.getString("OFFLINE_JSON", null);
        if (savedJson != null) {
            try {
                WeatherModel weather = parseJsonToWeatherModel(savedJson);
                callback.onSuccess(weather, true);
            } catch (JSONException e) {
                callback.onError("No internet, and saved data is corrupted.");
            }
        } else {
            callback.onError("No internet connection and no saved data found.");
        }
    }

    private WeatherModel parseJsonToWeatherModel(String jsonString) throws JSONException {
        JSONObject json = new JSONObject(jsonString);

        JSONObject currentObj = json.getJSONObject("current");
        double currentTemp = currentObj.getDouble("temperature_2m");
        double feelsLike = currentObj.getDouble("apparent_temperature");
        boolean isDay = currentObj.getInt("is_day") == 1;
        int weatherCode = currentObj.getInt("weather_code");
        double rainVol = currentObj.getDouble("precipitation");
        int humidity = currentObj.getInt("relative_humidity_2m");
        double windSpeed = currentObj.getDouble("wind_speed_10m");

        JSONObject dailyObj = json.getJSONObject("daily");
        double yesterdayTemp = dailyObj.getJSONArray("temperature_2m_max").getDouble(0);
        double currentUvIndex = dailyObj.getJSONArray("uv_index_max").getDouble(1);

        String rawCurrentSunrise = dailyObj.getJSONArray("sunrise").getString(1);
        String rawCurrentSunset = dailyObj.getJSONArray("sunset").getString(1);
        String currentSunriseTime = rawCurrentSunrise.substring(rawCurrentSunrise.length() - 5);
        String currentSunsetTime = rawCurrentSunset.substring(rawCurrentSunset.length() - 5);

        List<DailyForecastModel> weeklyForecast = new ArrayList<>();
        JSONArray dailyTimes = dailyObj.getJSONArray("time");
        JSONArray dailyMaxTemps = dailyObj.getJSONArray("temperature_2m_max");
        JSONArray dailyMinTemps = dailyObj.getJSONArray("temperature_2m_min");
        JSONArray dailyCodes = dailyObj.getJSONArray("weather_code");
        JSONArray dailyRainChance = dailyObj.getJSONArray("precipitation_probability_max");
        JSONArray dailyRainSum = dailyObj.getJSONArray("precipitation_sum");
        JSONArray dailyUvArrays = dailyObj.getJSONArray("uv_index_max");
        JSONArray dailyWindArrays = dailyObj.getJSONArray("wind_speed_10m_max");
        JSONArray dailySunriseArrays = dailyObj.getJSONArray("sunrise");
        JSONArray dailySunsetArrays = dailyObj.getJSONArray("sunset");

        for (int i = 1; i < dailyTimes.length(); i++) {
            String rSun = dailySunriseArrays.getString(i);
            String rSet = dailySunsetArrays.getString(i);

            weeklyForecast.add(new DailyForecastModel(
                    dailyTimes.getString(i),
                    dailyMaxTemps.getDouble(i),
                    dailyMinTemps.getDouble(i),
                    dailyCodes.getInt(i),
                    dailyRainChance.getInt(i),
                    dailyRainSum.getDouble(i),
                    dailyUvArrays.getDouble(i),
                    dailyWindArrays.getDouble(i),
                    rSun.substring(rSun.length() - 5),
                    rSet.substring(rSet.length() - 5)
            ));
        }

        JSONObject hourlyObj = json.getJSONObject("hourly");
        JSONArray hTimes = hourlyObj.getJSONArray("time");
        JSONArray hTemps = hourlyObj.getJSONArray("temperature_2m");
        JSONArray hCodes = hourlyObj.getJSONArray("weather_code");
        JSONArray hPrecip = hourlyObj.getJSONArray("precipitation_probability");

        String currentTimeKey = currentObj.getString("time");
        String currentHourPrefix = currentTimeKey.length() >= 13 ? currentTimeKey.substring(0, 13) : currentTimeKey;

        int startIndex = 0;
        for (int i = 0; i < hTimes.length(); i++) {
            if (hTimes.getString(i).startsWith(currentHourPrefix)) {
                startIndex = i;
                break;
            }
        }

        List<HourlyForecastModel> hourlyForecast = new ArrayList<>();
        for (int i = startIndex; i < startIndex + 24 && i < hTimes.length(); i++) {
            hourlyForecast.add(new HourlyForecastModel(
                    hTimes.getString(i), hTemps.getDouble(i),
                    hCodes.getInt(i), hPrecip.getInt(i)
            ));
        }

        return new WeatherModel(currentTemp, feelsLike, yesterdayTemp, rainVol, humidity, windSpeed, currentUvIndex,
                weatherCode, isDay, currentSunriseTime, currentSunsetTime, hourlyForecast, weeklyForecast);
    }
}