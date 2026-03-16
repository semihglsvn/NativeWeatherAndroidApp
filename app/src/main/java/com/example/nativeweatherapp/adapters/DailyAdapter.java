package com.example.nativeweatherapp.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nativeweatherapp.DailyDetailActivity;
import com.example.nativeweatherapp.R;
import com.example.nativeweatherapp.models.DailyForecastModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DailyAdapter extends RecyclerView.Adapter<DailyAdapter.DailyViewHolder> {

    private final List<DailyForecastModel> forecastList;
    private final String currentUnit;

    public DailyAdapter(List<DailyForecastModel> forecastList, String currentUnit) {
        this.forecastList = forecastList;
        this.currentUnit = currentUnit;
    }

    @NonNull
    @Override
    public DailyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Make sure this matches your XML file name!
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_daily, parent, false);
        return new DailyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DailyViewHolder holder, int position) {
        DailyForecastModel day = forecastList.get(position);

        // 1. Safe Date Formatting
// 1. Safe Date Formatting
        String displayDay = day.getDate();
        try {
            // We use Locale.ENGLISH here too just to be safe when reading "yyyy-MM-dd"
            SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
            Date date = inFormat.parse(day.getDate());
            if (date != null) {
                // This forces the output to always be English (e.g., "Wednesday")
                SimpleDateFormat outFormat = new SimpleDateFormat("EEEE", Locale.ENGLISH);
                displayDay = outFormat.format(date);
            }
        } catch (ParseException e) {
            // If something goes wrong, it prints the error to Logcat
            // and just safely displays the raw date (e.g. "2026-03-11") instead of crashing.
            e.printStackTrace();
        }
        holder.tvDailyDay.setText(displayDay);

        // 2. Set Temperatures
        String maxT = formatTemperature(day.getMaxTemp());
        String minT = formatTemperature(day.getMinTemp());
        holder.tvDailyTemps.setText(maxT + " / " + minT);

        // 3. Set Icon
        holder.ivDailyIcon.setImageResource(getWeatherIconResource(day.getWeatherCode()));

        // 4. Set Rain Text (ALWAYS SHOW, NO EMOJI)
        holder.tvDailyRain.setText(day.getRainChance() + "% (" + day.getRainAmount() + "mm)");

        // 5. The Click Listener
        holder.itemView.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, DailyDetailActivity.class);
            intent.putExtra("DAY_DATA", day);
            intent.putExtra("UNIT", currentUnit);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return forecastList.size();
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

    // Wiring up the ViewHolder
    static class DailyViewHolder extends RecyclerView.ViewHolder {
        TextView tvDailyDay, tvDailyTemps, tvDailyRain;
        ImageView ivDailyIcon, ivRaindrop;

        public DailyViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDailyDay = itemView.findViewById(R.id.tvDailyDay);
            tvDailyTemps = itemView.findViewById(R.id.tvDailyTemps);
            tvDailyRain = itemView.findViewById(R.id.tvDailyRain);
            ivDailyIcon = itemView.findViewById(R.id.ivDailyIcon);
            ivRaindrop = itemView.findViewById(R.id.ivRaindrop);
        }
    }
}