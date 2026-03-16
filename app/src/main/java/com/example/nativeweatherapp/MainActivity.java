package com.example.nativeweatherapp;

import android.Manifest;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.ListPopupWindow;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.splashscreen.SplashScreen;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.nativeweatherapp.adapters.DailyAdapter;
import com.example.nativeweatherapp.adapters.HourlyAdapter;
import com.example.nativeweatherapp.models.LocationModel;
import com.example.nativeweatherapp.models.WeatherModel;
import com.example.nativeweatherapp.network.GeocodingClient;
import com.example.nativeweatherapp.network.WeatherApiClient;
import com.example.nativeweatherapp.widget.WeatherWidgetProvider;
import com.example.nativeweatherapp.worker.WidgetUpdateWorker;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private AutoCompleteTextView etSearchCity;
    private ImageView ivSettings, ivWeatherIcon;
    private TextView tvCityName, tvMainTemp, tvFeelsLike, tvComparison;
    private TextView tvRainAmount, tvRainChance, tvUvIndex, tvWindSpeed, tvSunTitle, tvSunTime, tvErrorBanner;
    private RecyclerView rvHourlyForecast, rvDailyForecast;
    private SwipeRefreshLayout swipeRefresh;

    private GeocodingClient geocoder;
    private WeatherApiClient weatherApi;
    private FusedLocationProviderClient fusedLocationClient;

    private String currentUnit;
    private SharedPreferences prefs;
    private WeatherModel currentWeather;

    private long latestSearchTime = 0;
    private ListPopupWindow historyPopup;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) fetchDeviceLocation();
                else Toast.makeText(this, "Location denied. Please use search.", Toast.LENGTH_LONG).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        geocoder = new GeocodingClient();
        weatherApi = new WeatherApiClient(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        prefs = getSharedPreferences("WeatherAppPrefs", Context.MODE_PRIVATE);
        currentUnit = prefs.getString("UNIT", "C");

        etSearchCity = findViewById(R.id.etSearchCity);
        ivSettings = findViewById(R.id.ivSettings);
        ivWeatherIcon = findViewById(R.id.ivWeatherIcon);
        tvCityName = findViewById(R.id.tvCityName);
        tvMainTemp = findViewById(R.id.tvMainTemp);
        tvFeelsLike = findViewById(R.id.tvFeelsLike);
        tvComparison = findViewById(R.id.tvComparison);
        tvRainAmount = findViewById(R.id.tvRainAmount);
        tvRainChance = findViewById(R.id.tvRainChance);
        tvUvIndex = findViewById(R.id.tvUvIndex);
        tvWindSpeed = findViewById(R.id.tvWindSpeed);
        tvSunTitle = findViewById(R.id.tvSunTitle);
        tvSunTime = findViewById(R.id.tvSunTime);
        tvErrorBanner = findViewById(R.id.tvErrorBanner);
        rvHourlyForecast = findViewById(R.id.rvHourlyForecast);
        rvDailyForecast = findViewById(R.id.rvDailyForecast);
        swipeRefresh = findViewById(R.id.swipeRefresh);

        rvHourlyForecast.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvDailyForecast.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        rvDailyForecast.setNestedScrollingEnabled(false);

        swipeRefresh.setOnRefreshListener(() -> {
            float lat = prefs.getFloat("SAVED_LAT", 0);
            float lon = prefs.getFloat("SAVED_LON", 0);
            String city = prefs.getString("SAVED_CITY", "Unknown");

            if (lat != 0 && lon != 0) {
                fetchWeatherByCoordinates(city, lat, lon);
            } else {
                swipeRefresh.setRefreshing(false);
            }
        });

        ivSettings.setOnClickListener(v -> showUnitMenu());

        setupAutocomplete();
        scheduleDailyNotification();

        String savedCity = prefs.getString("SAVED_CITY", null);
        if (savedCity != null && !savedCity.equals("Current Location")) {
            float lat = prefs.getFloat("SAVED_LAT", 0);
            float lon = prefs.getFloat("SAVED_LON", 0);
            fetchWeatherByCoordinates(savedCity, lat, lon);
        } else {
            checkLocationPermissionAndFetch();
        }
    }

    private void setupAutocomplete() {
        final List<LocationModel> currentSuggestions = new ArrayList<>();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        etSearchCity.setAdapter(adapter);

        // Show history when clicking into the search bar
        etSearchCity.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && etSearchCity.getText().toString().trim().isEmpty()) {
                showHistoryPopup();
            }
        });

        etSearchCity.setOnClickListener(v -> {
            if (etSearchCity.getText().toString().trim().isEmpty()) {
                showHistoryPopup();
            }
        });

        etSearchCity.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() == 0) {
                    showHistoryPopup();
                } else {
                    // Hide history popup if they start typing
                    if (historyPopup != null && historyPopup.isShowing()) {
                        historyPopup.dismiss();
                    }

                    if (s.length() >= 2) {
                        final long searchTime = System.currentTimeMillis();
                        latestSearchTime = searchTime;

                        geocoder.searchCities(s.toString(), new GeocodingClient.CitySearchCallback() {
                            @Override
                            public void onSuccess(List<LocationModel> cities) {
                                runOnUiThread(() -> {
                                    if (searchTime != latestSearchTime) return;

                                    currentSuggestions.clear();
                                    adapter.clear();

                                    // Filter out duplicate city names
                                    List<String> seenNames = new ArrayList<>();
                                    for (LocationModel city : cities) {
                                        String name = city.getCityName();
                                        if (!seenNames.contains(name)) {
                                            seenNames.add(name);
                                            currentSuggestions.add(city);
                                            adapter.add(name);
                                        }
                                    }
                                    adapter.notifyDataSetChanged();
                                    etSearchCity.showDropDown();
                                });
                            }
                            @Override
                            public void onError(String error) { }
                        });
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Click listener for LIVE API searches
        etSearchCity.setOnItemClickListener((parent, view, position, id) -> {
            String clickedText = (String) parent.getItemAtPosition(position);

            // Perfectly match the string you clicked with the hidden data
            for (LocationModel city : currentSuggestions) {
                if (city.getCityName().equalsIgnoreCase(clickedText.trim())) {
                    closeKeyboardAndFetch(city);
                    break;
                }
            }
        });
    }

    private void showHistoryPopup() {
        String history = prefs.getString("SEARCH_HISTORY", "");
        if (history.isEmpty()) return;

        String[] items = history.split(";");
        int count = Math.min(items.length, 3);

        List<LocationModel> historyLocs = new ArrayList<>();
        List<String> displayNames = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            String[] data = items[i].split("\\|");
            if (data.length == 3) {
                historyLocs.add(new LocationModel(data[0], Double.parseDouble(data[1]), Double.parseDouble(data[2])));
                displayNames.add("⏱ " + data[0]);
            }
        }

        if (historyPopup == null) {
            historyPopup = new ListPopupWindow(this);
            historyPopup.setAnchorView(etSearchCity);

            // This completely stops the "Requires Double Click" issue
            historyPopup.setModal(true);
            historyPopup.setInputMethodMode(ListPopupWindow.INPUT_METHOD_NOT_NEEDED);
        }

        // Must be outside the 'if' block to avoid the "stale list" bug
        historyPopup.setOnItemClickListener((parent, view, position, id) -> {
            LocationModel loc = historyLocs.get(position);
            historyPopup.dismiss();
            closeKeyboardAndFetch(loc);
        });

        ArrayAdapter<String> historyAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, displayNames);
        historyPopup.setAdapter(historyAdapter);
        historyPopup.show();
    }

    private void closeKeyboardAndFetch(LocationModel loc) {
        etSearchCity.clearFocus();
        etSearchCity.setText("");
        etSearchCity.dismissDropDown(); // Force dropdown closed
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(etSearchCity.getWindowToken(), 0);

        saveLocationToPreferences(loc.getCityName(), (float) loc.getLatitude(), (float) loc.getLongitude());
        fetchWeatherByCoordinates(loc.getCityName(), loc.getLatitude(), loc.getLongitude());
    }

    private void addToHistory(String name, float lat, float lon) {
        String history = prefs.getString("SEARCH_HISTORY", "");
        String entry = name + "|" + lat + "|" + lon;

        ArrayList<String> newHistoryList = new ArrayList<>();
        newHistoryList.add(entry);

        if (!history.isEmpty()) {
            for (String item : history.split(";")) {
                if (!item.startsWith(name + "|") && newHistoryList.size() < 3) {
                    newHistoryList.add(item);
                }
            }
        }
        prefs.edit().putString("SEARCH_HISTORY", String.join(";", newHistoryList)).apply();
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
                    String cityName = "Unknown Location";
                    try {
                        Geocoder geocoderUtils = new Geocoder(MainActivity.this, Locale.getDefault());
                        List<Address> addresses = geocoderUtils.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                        if (addresses != null && !addresses.isEmpty()) {
                            cityName = addresses.get(0).getLocality();
                            if (cityName == null) {
                                cityName = addresses.get(0).getSubAdminArea();
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    saveLocationToPreferences(cityName, (float) location.getLatitude(), (float) location.getLongitude());
                    fetchWeatherByCoordinates(cityName, location.getLatitude(), location.getLongitude());
                } else {
                    showError("Emulator GPS empty. Use the search bar!");
                }
            });
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }

    private void fetchWeatherByCoordinates(String displayCityName, double lat, double lon) {
        weatherApi.getWeather(lat, lon, new WeatherApiClient.WeatherCallback() {
            @Override
            public void onSuccess(WeatherModel weather, boolean isOffline) {
                runOnUiThread(() -> {
                    swipeRefresh.setRefreshing(false);
                    updateUI(displayCityName, weather);

                    if (isOffline) {
                        tvErrorBanner.setText("Offline Mode: Showing saved data");
                        tvErrorBanner.setVisibility(View.VISIBLE);
                        tvErrorBanner.setBackgroundColor(Color.parseColor("#CC0000"));
                    } else {
                        tvErrorBanner.setVisibility(View.GONE);
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> swipeRefresh.setRefreshing(false));
                showError(error);
            }
        });
    }

    private void saveLocationToPreferences(String cityName, float lat, float lon) {
        String cleanName = cleanLocationName(cityName);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("SAVED_CITY", cleanName);
        editor.putFloat("SAVED_LAT", lat);
        editor.putFloat("SAVED_LON", lon);
        editor.apply();
    }

    private void scheduleDailyNotification() {
        // This is the only one you need for the final app
        PeriodicWorkRequest widgetRequest = new PeriodicWorkRequest.Builder(
                WidgetUpdateWorker.class, 30, TimeUnit.MINUTES)
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "WidgetAutoUpdate",
                ExistingPeriodicWorkPolicy.KEEP, // Keep existing timer if it's already running
                widgetRequest
        );
    }

    private void updateUI(String cityName, WeatherModel weather) {
        currentWeather = weather;
        String cleanName = cleanLocationName(cityName);
        tvCityName.setText(cleanName);

        tvMainTemp.setText(formatTemperature(weather.getCurrentTemp()));
        tvFeelsLike.setText("Feels like: " + formatTemperature(weather.getFeelsLikeTemp()));

        double cur = getRawConvertedTemp(weather.getCurrentTemp());
        double yes = getRawConvertedTemp(weather.getYesterdayTemp());
        double diff = cur - yes;
        String diffText = String.format(Locale.getDefault(), "%.1f", Math.abs(diff));

        if (diff > 0.1) tvComparison.setText(diffText + "° warmer than yesterday");
        else if (diff < -0.1) tvComparison.setText(diffText + "° colder than yesterday");
        else tvComparison.setText("Same as yesterday");

        tvRainAmount.setText(weather.getRainVolumeMm() + " mm");
        tvRainChance.setText(weather.getHumidityPercent() + "%");
        tvUvIndex.setText(String.valueOf(weather.getUvIndex()));
        tvWindSpeed.setText(weather.getWindSpeed() + " km/h");

        if (weather.getIsDay()) {
            tvSunTitle.setText("SUNSET");
            tvSunTime.setText(weather.getSunsetTime());
        } else {
            tvSunTitle.setText("SUNRISE");
            tvSunTime.setText(weather.getSunriseTime());
        }

        ivWeatherIcon.setImageResource(getWeatherIconResource(weather.getWeatherConditionCode(), weather.getIsDay()));

        rvHourlyForecast.setAdapter(new HourlyAdapter(weather.getHourlyForecast(), currentUnit));
        rvDailyForecast.setAdapter(new DailyAdapter(weather.getWeeklyForecast(), currentUnit));

        addToHistory(cleanName, (float)prefs.getFloat("SAVED_LAT", 0), (float)prefs.getFloat("SAVED_LON", 0));

        // Ping the widget so it redraws its interface
        Intent intent = new Intent(this, WeatherWidgetProvider.class);
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        int[] ids = AppWidgetManager.getInstance(this).getAppWidgetIds(new ComponentName(this, WeatherWidgetProvider.class));
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
        sendBroadcast(intent);
    }

    private String cleanLocationName(String rawName) {
        if (rawName == null) return "Unknown";
        String[] parts = rawName.split(",");
        ArrayList<String> unique = new ArrayList<>();
        for (String p : parts) {
            String trimmed = p.trim();
            if (!unique.contains(trimmed)) unique.add(trimmed);
        }
        return String.join(", ", unique);
    }

    private double getRawConvertedTemp(double rawCelsius) {
        if (currentUnit.equals("F")) return (rawCelsius * 9/5) + 32;
        if (currentUnit.equals("K")) return rawCelsius + 273.15;
        return rawCelsius;
    }

    private String formatTemperature(double rawCelsius) {
        return String.format(Locale.getDefault(), "%.1f°", getRawConvertedTemp(rawCelsius));
    }

    private void showUnitMenu() {
        PopupMenu popup = new PopupMenu(this, ivSettings);
        popup.getMenu().add("Celsius (°C)");
        popup.getMenu().add("Fahrenheit (°F)");
        popup.getMenu().add("Kelvin (K)");
        popup.setOnMenuItemClickListener(item -> {
            if (item.getTitle().toString().contains("Celsius")) currentUnit = "C";
            else if (item.getTitle().toString().contains("Fahrenheit")) currentUnit = "F";
            else currentUnit = "K";
            prefs.edit().putString("UNIT", currentUnit).apply();
            if (currentWeather != null) updateUI(tvCityName.getText().toString(), currentWeather);
            return true;
        });
        popup.show();
    }

    private int getWeatherIconResource(int weatherCode, boolean isDay) {
        if (weatherCode == 0) return isDay ? R.drawable.ic_sunny : R.drawable.ic_clear_night;
        else if (weatherCode >= 1 && weatherCode <= 3) return isDay ? R.drawable.ic_partly_cloudy_day : R.drawable.ic_partly_cloudy_night;
        else if (weatherCode == 45 || weatherCode == 48) return R.drawable.ic_fog;
        else if ((weatherCode >= 51 && weatherCode <= 67) || (weatherCode >= 80 && weatherCode <= 82)) return R.drawable.ic_rain;
        else if ((weatherCode >= 71 && weatherCode <= 77) || (weatherCode >= 85 && weatherCode <= 86)) return R.drawable.ic_snow;
        else if (weatherCode >= 95 && weatherCode <= 99) return R.drawable.ic_thunder;
        else return R.drawable.ic_cloudy;
    }

    private void showError(String message) {
        runOnUiThread(() -> {
            tvErrorBanner.setText("Connection Error: " + message);
            tvErrorBanner.setVisibility(View.VISIBLE);
            tvErrorBanner.setBackgroundColor(Color.parseColor("#CC0000"));
        });
    }
}