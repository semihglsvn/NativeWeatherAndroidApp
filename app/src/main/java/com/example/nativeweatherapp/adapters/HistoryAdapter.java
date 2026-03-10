package com.example.nativeweatherapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.nativeweatherapp.R;
import com.example.nativeweatherapp.models.LocationModel;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
    private final List<LocationModel> historyList;
    private final OnHistoryClickListener listener;

    public interface OnHistoryClickListener {
        void onCityClick(LocationModel location);
    }

    public HistoryAdapter(List<LocationModel> historyList, OnHistoryClickListener listener) {
        this.historyList = historyList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history_chip, parent, false);        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocationModel location = historyList.get(position);
        holder.tvChipName.setText(location.getCityName());
        holder.itemView.setOnClickListener(v -> listener.onCityClick(location));
    }

    @Override
    public int getItemCount() { return historyList.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvChipName;
        ViewHolder(View itemView) { super(itemView); tvChipName = itemView.findViewById(R.id.tvChipName); }
    }
}