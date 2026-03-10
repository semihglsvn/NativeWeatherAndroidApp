package com.example.nativeweatherapp.network;

import com.example.nativeweatherapp.models.LocationModel;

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

public class GeocodingClient {
    private final OkHttpClient client = new OkHttpClient();

    public interface LocationCallback {
        void onSuccess(LocationModel location);
        void onError(String error);
    }

    public interface CitySearchCallback {
        void onSuccess(List<LocationModel> cities);
        void onError(String error);
    }

    public void getCoordinates(String cityName, LocationCallback callback) {
        String url = "https://geocoding-api.open-meteo.com/v1/search?name=" + cityName + "&count=1&language=en&format=json";

        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError(e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        if (json.has("results")) {
                            JSONObject firstResult = json.getJSONArray("results").getJSONObject(0);
                            String name = firstResult.getString("name");
                            double lat = firstResult.getDouble("latitude");
                            double lon = firstResult.getDouble("longitude");
                            callback.onSuccess(new LocationModel(name, lat, lon));
                        } else {
                            callback.onError("City not found");
                        }
                    } catch (JSONException e) {
                        callback.onError("Parsing error");
                    }
                } else {
                    callback.onError("Server error");
                }
            }
        });
    }

    public void searchCities(String query, CitySearchCallback callback) {
        String url = "https://geocoding-api.open-meteo.com/v1/search?name=" + query + "&count=5&language=en&format=json";

        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError(e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        List<LocationModel> suggestions = new ArrayList<>();

                        if (json.has("results")) {
                            JSONArray results = json.getJSONArray("results");
                            for (int i = 0; i < results.length(); i++) {
                                JSONObject obj = results.getJSONObject(i);

                                String name = obj.getString("name");

                                // THE FIX: Append the Province/State first
                                if (obj.has("admin1")) {
                                    name += ", " + obj.getString("admin1");
                                }

                                // THE FIX: Then append the Country
                                if (obj.has("country")) {
                                    name += ", " + obj.getString("country");
                                }

                                double lat = obj.getDouble("latitude");
                                double lon = obj.getDouble("longitude");

                                suggestions.add(new LocationModel(name, lat, lon));
                            }
                        }
                        callback.onSuccess(suggestions);
                    } catch (JSONException e) {
                        callback.onError("Parsing error");
                    }
                } else {
                    callback.onError("Server error");
                }
            }
        });
    }}