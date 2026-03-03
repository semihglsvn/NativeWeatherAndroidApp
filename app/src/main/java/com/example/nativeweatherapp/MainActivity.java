package com.example.nativeweatherapp;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.nativeweatherapp.models.LocationModel;
import com.example.nativeweatherapp.models.WeatherModel;
import com.example.nativeweatherapp.network.GeocodingClient;
import com.example.nativeweatherapp.network.WeatherApiClient;
import com.example.nativeweatherapp.worker.WeatherDailyWorker;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private EditText etSearchCity;
    private Button btnSearch;
    private TextView tvCityName, tvMainTemp, tvComparison, tvRainChance, tvRainAmount;
    private ImageView ivWeatherIcon;

    private GeocodingClient geocoder;
    private WeatherApiClient weatherApi;
    private FusedLocationProviderClient fusedLocationClient;

    private String currentUnit = "K";
    private SharedPreferences prefs;

    // Modern Android way to ask for permissions
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    fetchDeviceLocation();
                } else {
                    Toast.makeText(this, "Location denied. Please use the search bar.", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        geocoder = new GeocodingClient();
        weatherApi = new WeatherApiClient();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        prefs = getSharedPreferences("WeatherAppPrefs", Context.MODE_PRIVATE);

        etSearchCity = findViewById(R.id.etSearchCity);
        btnSearch = findViewById(R.id.btnSearch);
        tvCityName = findViewById(R.id.tvCityName);
        tvMainTemp = findViewById(R.id.tvMainTemp);
        tvComparison = findViewById(R.id.tvComparison);
        tvRainChance = findViewById(R.id.tvRainChance);
        tvRainAmount = findViewById(R.id.tvRainAmount);
        ivWeatherIcon = findViewById(R.id.ivWeatherIcon);

        btnSearch.setOnClickListener(v -> {
            String city = etSearchCity.getText().toString().trim();
            if (!city.isEmpty()) {
                fetchWeatherForCity(city);
            }
        });

        // Start the background worker schedule
        scheduleDailyNotification();

        // Check for GPS permissions on startup
        checkLocationPermissionAndFetch();
    }

    private void checkLocationPermissionAndFetch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchDeviceLocation();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
    }

    private void fetchDeviceLocation() {
        try {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    double lat = location.getLatitude();
                    double lon = location.getLongitude();

                    // Reverse geocoding (getting city name from coordinates) requires a different API endpoint,
                    // so we will label it "Current Location" for now.
                    saveLocationToPreferences("Current Location", (float) lat, (float) lon);
                    fetchWeatherByCoordinates("Current Location", lat, lon);
                } else {
                    Toast.makeText(this, "Could not get GPS signal. Try searching.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }

    private void fetchWeatherForCity(String cityName) {
        geocoder.getCoordinates(cityName, new GeocodingClient.LocationCallback() {
            @Override
            public void onSuccess(LocationModel location) {
                saveLocationToPreferences(location.getCityName(), (float) location.getLatitude(), (float) location.getLongitude());
                fetchWeatherByCoordinates(location.getCityName(), location.getLatitude(), location.getLongitude());
            }

            @Override
            public void onError(String error) {
                showError(error);
            }
        });
    }

    private void fetchWeatherByCoordinates(String displayCityName, double lat, double lon) {
        weatherApi.getWeather(lat, lon, new WeatherApiClient.WeatherCallback() {
            @Override
            public void onSuccess(WeatherModel weather) {
                runOnUiThread(() -> updateUI(displayCityName, weather));
            }

            @Override
            public void onError(String error) {
                showError(error);
            }
        });
    }

    private void saveLocationToPreferences(String cityName, float lat, float lon) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("SAVED_CITY", cityName);
        editor.putFloat("SAVED_LAT", lat);
        editor.putFloat("SAVED_LON", lon);
        editor.apply();
    }

    private void scheduleDailyNotification() {
        PeriodicWorkRequest dailyWorkRequest = new PeriodicWorkRequest.Builder(
                WeatherDailyWorker.class, 24, TimeUnit.HOURS)
                .build();

        // This ensures only one background task is scheduled, even if you open the app 10 times
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "DailyWeatherBriefing",
                ExistingPeriodicWorkPolicy.KEEP,
                dailyWorkRequest
        );
    }

    private void updateUI(String cityName, WeatherModel weather) {
        tvCityName.setText(cityName);
        tvMainTemp.setText(formatTemperature(weather.getCurrentTemp()));

        double diff = weather.getCurrentTemp() - weather.getYesterdayTemp();
        String diffText = String.format("%.1f", Math.abs(diff));
        if (diff > 0) {
            tvComparison.setText(diffText + "° warmer than yesterday");
        } else if (diff < 0) {
            tvComparison.setText(diffText + "° colder than yesterday");
        } else {
            tvComparison.setText("Same temperature as yesterday");
        }

        tvRainAmount.setText("Vol: " + weather.getRainVolumeMm() + " mm");
        tvRainChance.setText("Humidity: " + weather.getHumidityPercent() + "%");
    }

    private String formatTemperature(double rawCelsius) {
        switch (currentUnit) {
            case "K":
                return String.format("%.1f K", rawCelsius + 273.15);
            case "F":
                return String.format("%.1f °F", (rawCelsius * 9/5) + 32);
            case "C":
            default:
                return String.format("%.1f °C", rawCelsius);
        }
    }

    private void showError(String message) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
    }
    // Maps WMO weather codes to our local image resources
    private int getWeatherIconResource(int weatherCode) {
        if (weatherCode == 0) {
            return R.drawable.ic_sunny; // Clear sky
        } else if (weatherCode >= 1 && weatherCode <= 3) {
            return R.drawable.ic_cloudy; // Mainly clear, partly cloudy, overcast
        } else if (weatherCode == 45 || weatherCode == 48) {
            return R.drawable.ic_fog; // Fog
        } else if ((weatherCode >= 51 && weatherCode <= 67) || (weatherCode >= 80 && weatherCode <= 82)) {
            return R.drawable.ic_rain; // Drizzle and Rain
        } else if ((weatherCode >= 71 && weatherCode <= 77) || (weatherCode >= 85 && weatherCode <= 86)) {
            return R.drawable.ic_snow; // Snowfall and Snow showers
        } else if (weatherCode >= 95 && weatherCode <= 99) {
            return R.drawable.ic_thunder; // Thunderstorm
        } else {
            return R.drawable.ic_cloudy; // Default fallback just in case
        }
    }
}