package com.example.nativeweatherapp.network;

import com.example.nativeweatherapp.models.LocationModel;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class GeocodingClient {
    private final OkHttpClient client = new OkHttpClient();

    // Interface to pass data back to MainActivity
    public interface LocationCallback {
        void onSuccess(LocationModel location);
        void onError(String error);
    }

    public void getCoordinates(String cityName, LocationCallback callback) {
        String url = "https://geocoding-api.open-meteo.com/v1/search?name=" + cityName + "&count=1&format=json";

        Request request = new Request.Builder().url(url).build();

        // enqueue() automatically runs this on a background thread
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

                    // Check if the API actually found the city
                    if (!json.has("results")) {
                        callback.onError("City not found");
                        return;
                    }

                    // Extract the first result from the array
                    JSONArray results = json.getJSONArray("results");
                    JSONObject cityData = results.getJSONObject(0);

                    String name = cityData.getString("name");
                    double lat = cityData.getDouble("latitude");
                    double lon = cityData.getDouble("longitude");

                    LocationModel location = new LocationModel(name, lat, lon);
                    callback.onSuccess(location);

                } catch (Exception e) {
                    callback.onError("Failed to parse location data");
                }
            }
        });
    }
}