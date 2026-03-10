package com.example.nativeweatherapp.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.widget.RemoteViews;
import com.example.nativeweatherapp.R;
import com.example.nativeweatherapp.MainActivity;
import androidx.core.content.res.ResourcesCompat;

import org.json.JSONObject;

public class WeatherWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_weather);

        // Keep the tap-to-launch functionality
        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent);

        // Read saved data
        SharedPreferences prefs = context.getSharedPreferences("WeatherAppPrefs", Context.MODE_PRIVATE);
        String savedCity = prefs.getString("SAVED_CITY", "Unknown");
        String offlineJson = prefs.getString("OFFLINE_JSON", null);
        String unit = prefs.getString("UNIT", "C");

        String tempString = "--°";

        if (offlineJson != null) {
            try {
                JSONObject json = new JSONObject(offlineJson);
                JSONObject currentObj = json.getJSONObject("current");

                double currentTemp = currentObj.getDouble("temperature_2m");
                int weatherCode = currentObj.getInt("weather_code");
                boolean isDay = currentObj.getInt("is_day") == 1;

                tempString = formatTemperature(currentTemp, unit);

                // Set the Pixel Art Weather Icon
                views.setImageViewResource(R.id.widgetIcon, getWeatherIconResource(weatherCode, isDay));

            } catch (Exception ignored) { }
        }

        // THE HACK: Paint the text into an image and send it to the widget!
        Bitmap textImage = buildTextBitmap(context, tempString, savedCity);
        if (textImage != null) {
            views.setImageViewBitmap(R.id.widgetTextImage, textImage);
        }

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    // --- THE DIGITAL CANVAS PRINTER ---
    private static Bitmap buildTextBitmap(Context context, String tempText, String cityText) {
        // 1. Load the custom font
        Typeface customFont = ResourcesCompat.getFont(context, R.font.monogram_extended);

        // 2. Setup the "Paintbrush" for the Temperature
        Paint tempPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tempPaint.setTypeface(customFont);
        tempPaint.setTextSize(110f); // Draw it huge so it stays crisp
        tempPaint.setColor(Color.WHITE);
        tempPaint.setShadowLayer(5f, 3f, 3f, Color.parseColor("#99000000"));
        tempPaint.setFakeBoldText(true);

        // 3. Setup the "Paintbrush" for the City
        Paint cityPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cityPaint.setTypeface(customFont);
        cityPaint.setTextSize(60f);
        cityPaint.setColor(Color.WHITE);
        cityPaint.setShadowLayer(4f, 2f, 2f, Color.parseColor("#99000000"));

        // 4. Measure how big our canvas needs to be
        Paint.FontMetrics tempMetrics = tempPaint.getFontMetrics();
        Paint.FontMetrics cityMetrics = cityPaint.getFontMetrics();

        float tempHeight = tempMetrics.descent - tempMetrics.ascent;
        float cityHeight = cityMetrics.descent - cityMetrics.ascent;

        int width = (int) Math.max(tempPaint.measureText(tempText), cityPaint.measureText(cityText)) + 20;
        int height = (int) (tempHeight + cityHeight + 10);

        if (width <= 0 || height <= 0) return null;

        // 5. Create the blank image and paint the words onto it
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float tempY = -tempMetrics.ascent;
        canvas.drawText(tempText, 5f, tempY, tempPaint);

        float cityY = tempY + tempMetrics.descent - cityMetrics.ascent + 5f;
        canvas.drawText(cityText, 5f, cityY, cityPaint);

        return bitmap; // Send the finished painting back to the widget!
    }

    private static String formatTemperature(double rawCelsius, String currentUnit) {
        switch (currentUnit) {
            case "K": return String.format("%.1f°", rawCelsius + 273.15);
            case "F": return String.format("%.1f°", (rawCelsius * 9/5) + 32);
            case "C": default: return String.format("%.1f°", rawCelsius);
        }
    }

    private static int getWeatherIconResource(int weatherCode, boolean isDay) {
        if (weatherCode == 0) return isDay ? R.drawable.ic_sunny : R.drawable.ic_clear_night;
        else if (weatherCode >= 1 && weatherCode <= 3) return isDay ? R.drawable.ic_partly_cloudy_day : R.drawable.ic_partly_cloudy_night;
        else if (weatherCode == 45 || weatherCode == 48) return R.drawable.ic_fog;
        else if ((weatherCode >= 51 && weatherCode <= 67) || (weatherCode >= 80 && weatherCode <= 82)) return R.drawable.ic_rain;
        else if ((weatherCode >= 71 && weatherCode <= 77) || (weatherCode >= 85 && weatherCode <= 86)) return R.drawable.ic_snow;
        else if (weatherCode >= 95 && weatherCode <= 99) return R.drawable.ic_thunder;
        else return R.drawable.ic_cloudy;
    }
}