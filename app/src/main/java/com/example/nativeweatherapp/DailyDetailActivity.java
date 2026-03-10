package com.example.nativeweatherapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nativeweatherapp.models.DailyForecastModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DailyDetailActivity extends AppCompatActivity {

    private String currentUnit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_detail);

        TextView tvBackBtn = findViewById(R.id.tvBackBtn);
        ImageView ivDetailIcon = findViewById(R.id.ivDetailIcon);
        TextView tvDetailDay = findViewById(R.id.tvDetailDay);
        TextView tvDetailDate = findViewById(R.id.tvDetailDate);
        TextView tvDetailTemps = findViewById(R.id.tvDetailTemps);
        TextView tvDetailRain = findViewById(R.id.tvDetailRain);
        TextView tvDetailWindUv = findViewById(R.id.tvDetailWindUv);
        TextView tvDetailSun = findViewById(R.id.tvDetailSun);

        tvBackBtn.setOnClickListener(v -> finish());

        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("DAY_DATA")) {
            DailyForecastModel dayData = (DailyForecastModel) intent.getSerializableExtra("DAY_DATA");
            currentUnit = intent.getStringExtra("UNIT");

            if (dayData != null) {
                ivDetailIcon.setImageResource(getWeatherIconResource(dayData.getWeatherCode()));

                formatAndSetDates(dayData.getDate(), tvDetailDay, tvDetailDate);

                String maxT = formatTemperature(dayData.getMaxTemp());
                String minT = formatTemperature(dayData.getMinTemp());
                tvDetailTemps.setText("High: " + maxT + "  Low: " + minT);

                tvDetailRain.setText("Chance: " + dayData.getRainChance() + "%  |  Amount: " + dayData.getRainAmount() + "mm");

                // Format UV Level
                String uvLevel = "Safe";
                if (dayData.getUvIndex() >= 3 && dayData.getUvIndex() < 6) uvLevel = "Moderate";
                else if (dayData.getUvIndex() >= 6 && dayData.getUvIndex() < 8) uvLevel = "High";
                else if (dayData.getUvIndex() >= 8 && dayData.getUvIndex() < 11) uvLevel = "V. High";
                else if (dayData.getUvIndex() >= 11) uvLevel = "Extreme";

                tvDetailWindUv.setText("Wind: " + dayData.getWindSpeed() + " km/h  |  UV: " + dayData.getUvIndex() + " (" + uvLevel + ")");

                tvDetailSun.setText("Sunrise: " + dayData.getSunrise() + "  |  Sunset: " + dayData.getSunset());
            }
        }
    }

    private void formatAndSetDates(String rawDate, TextView dayView, TextView dateView) {
        try {
            SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = inFormat.parse(rawDate);
            if (date != null) {
                SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());
                SimpleDateFormat fullDateFormat = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault());
                dayView.setText(dayFormat.format(date));
                dateView.setText(fullDateFormat.format(date));
            } else {
                dayView.setText(rawDate);
                dateView.setText("");
            }
        } catch (ParseException e) {
            dayView.setText(rawDate);
            dateView.setText("");
        }
    }

    private String formatTemperature(double rawCelsius) {
        switch (currentUnit != null ? currentUnit : "C") {
            case "K": return String.format(Locale.getDefault(), "%.0f°", rawCelsius + 273.15);
            case "F": return String.format(Locale.getDefault(), "%.0f°", (rawCelsius * 9/5) + 32);
            case "C": default: return String.format(Locale.getDefault(), "%.0f°", rawCelsius);
        }
    }

    private int getWeatherIconResource(int weatherCode) {
        if (weatherCode == 0) return R.drawable.ic_sunny;
        else if (weatherCode >= 1 && weatherCode <= 3) return R.drawable.ic_partly_cloudy_day;
        else if (weatherCode == 45 || weatherCode == 48) return R.drawable.ic_fog;
        else if ((weatherCode >= 51 && weatherCode <= 67) || (weatherCode >= 80 && weatherCode <= 82)) return R.drawable.ic_rain;
        else if ((weatherCode >= 71 && weatherCode <= 77) || (weatherCode >= 85 && weatherCode <= 86)) return R.drawable.ic_snow;
        else if (weatherCode >= 95 && weatherCode <= 99) return R.drawable.ic_thunder;
        else return R.drawable.ic_cloudy;
    }
}