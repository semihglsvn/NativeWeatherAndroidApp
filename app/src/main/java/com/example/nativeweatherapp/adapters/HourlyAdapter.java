package com.example.nativeweatherapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.nativeweatherapp.R;
import com.example.nativeweatherapp.models.HourlyForecastModel;
import java.util.List;

public class HourlyAdapter extends RecyclerView.Adapter<HourlyAdapter.HourlyViewHolder> {

    private final List<HourlyForecastModel> hourlyList;
    private final String currentUnit;

    public HourlyAdapter(List<HourlyForecastModel> hourlyList, String currentUnit) {
        this.hourlyList = hourlyList;
        this.currentUnit = currentUnit;
    }

    @NonNull
    @Override
    public HourlyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hourly, parent, false);
        return new HourlyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HourlyViewHolder holder, int position) {
        HourlyForecastModel model = hourlyList.get(position);

        String rawTime = model.getTime();
        String displayTime = rawTime.substring(rawTime.length() - 5);
        holder.tvTime.setText(displayTime);
        holder.tvTemp.setText(formatTemperature(model.getTemperature()));

        int hour = Integer.parseInt(displayTime.substring(0, 2));
        boolean isDay = (hour >= 6 && hour <= 18);
        holder.ivIcon.setImageResource(getWeatherIconResource(model.getWeatherCode(), isDay));

        holder.tvRainChance.setText(model.getPrecipitationProbability() + "%");
    }

    @Override
    public int getItemCount() {
        return hourlyList != null ? hourlyList.size() : 0;
    }

    // THE FIX: Returns only the number and degree symbol
    private String formatTemperature(double rawCelsius) {
        switch (currentUnit) {
            case "K": return String.format("%.1f°", rawCelsius + 273.15);
            case "F": return String.format("%.1f°", (rawCelsius * 9 / 5) + 32);
            case "C": default: return String.format("%.1f°", rawCelsius);
        }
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

    public static class HourlyViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvTemp, tvRainChance;
        ImageView ivIcon;

        public HourlyViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvHourlyTime);
            tvTemp = itemView.findViewById(R.id.tvHourlyTemp);
            tvRainChance = itemView.findViewById(R.id.tvHourlyRainChance);
            ivIcon = itemView.findViewById(R.id.ivHourlyIcon);
        }
    }
}