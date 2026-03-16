package com.example.nativeweatherapp.worker;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.nativeweatherapp.network.WeatherApiClient;
import com.example.nativeweatherapp.widget.WeatherWidgetProvider;

public class WidgetUpdateWorker extends Worker {

    public WidgetUpdateWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences("WeatherAppPrefs", Context.MODE_PRIVATE);
        float lat = prefs.getFloat("SAVED_LAT", 0);
        float lon = prefs.getFloat("SAVED_LON", 0);

        if (lat != 0 && lon != 0) {
            WeatherApiClient weatherApi = new WeatherApiClient(context);
            // Fetch fresh data in the background
            weatherApi.getWeather(lat, lon, new WeatherApiClient.WeatherCallback() {
                @Override
                public void onSuccess(com.example.nativeweatherapp.models.WeatherModel weather, boolean isOffline) {
                    // Send broadcast to wake up the widget and redraw it
                    Intent intent = new Intent(context, WeatherWidgetProvider.class);
                    intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
                    int[] ids = AppWidgetManager.getInstance(context).getAppWidgetIds(new ComponentName(context, WeatherWidgetProvider.class));
                    intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
                    android.util.Log.d("WIDGET_TEST", "Background worker successfully fetched data and updated widget!");
                    context.sendBroadcast(intent);
                }

                @Override
                public void onError(String error) {}
            });
        }
        return Result.success();
    }
}