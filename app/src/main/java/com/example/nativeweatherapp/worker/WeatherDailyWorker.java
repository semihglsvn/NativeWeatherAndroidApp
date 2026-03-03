package com.example.nativeweatherapp.worker;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WeatherDailyWorker extends Worker {

    private static final String CHANNEL_ID = "weather_daily_channel";

    public WeatherDailyWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();

        // 1. Get the last searched or current location from local storage
        SharedPreferences prefs = context.getSharedPreferences("WeatherAppPrefs", Context.MODE_PRIVATE);

        // Default to an impossible coordinate (1000) to check if data exists
        float lat = prefs.getFloat("SAVED_LAT", 1000f);
        float lon = prefs.getFloat("SAVED_LON", 1000f);
        String cityName = prefs.getString("SAVED_CITY", "Your Location");

        // If no valid location is saved, quietly abort without sending a notification
        if (lat == 1000f || lon == 1000f) {
            return Result.success();
        }

        // 2. Build the API Request
        OkHttpClient client = new OkHttpClient();
        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat +
                "&longitude=" + lon +
                "&current=temperature_2m" +
                "&daily=temperature_2m_max" +
                "&past_days=1";

        Request request = new Request.Builder().url(url).build();

        try {
            // 3. Execute synchronously (safe because we are already on a background thread)
            Response response = client.newCall(request).execute();
            if (!response.isSuccessful() || response.body() == null) {
                return Result.retry(); // Tells Android to try again later if the network fails
            }

            String responseData = response.body().string();
            JSONObject json = new JSONObject(responseData);

            // Parse current and yesterday's temps (Raw Celsius)
            double currentTemp = json.getJSONObject("current").getDouble("temperature_2m");
            JSONArray maxTempArray = json.getJSONObject("daily").getJSONArray("temperature_2m_max");
            double yesterdayTemp = maxTempArray.getDouble(0);

            // 4. Calculate the difference and format the message
            // A difference of 1 degree Celsius is exactly the same as 1 degree Kelvin
            double diff = currentTemp - yesterdayTemp;
            String message;

            if (diff > 0) {
                message = String.format("%s is %.1f° warmer than yesterday.", cityName, diff);
            } else if (diff < 0) {
                message = String.format("%s is %.1f° colder than yesterday.", cityName, Math.abs(diff));
            } else {
                message = String.format("%s is the exact same temperature as yesterday.", cityName);
            }

            // 5. Fire the Notification
            sendNotification(cityName, message);

            return Result.success();

        } catch (Exception e) {
            return Result.failure();
        }
    }

    private void sendNotification(String title, String message) {
        NotificationManager notificationManager = (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);

        // Android 8.0+ requires a Notification Channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Daily Weather Briefing",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            notificationManager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info) // Default Android icon for now
                .setContentTitle(title + " Weather Update")
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        notificationManager.notify(1, builder.build());
    }
}