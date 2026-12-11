package com.thaibizsoftware.radio;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.ArrayList;
import java.util.List;

public class StationAdapter extends RecyclerView.Adapter<StationAdapter.ViewHolder> {

    private List<Station> stations;
    private List<Station> filteredStations;
    private OnStationClickListener listener;
    private int selectedPosition = -1;

    public interface OnStationClickListener {
        void onStationClick(Station station, int position);
    }

    public StationAdapter(List<Station> stations, OnStationClickListener listener) {
        this.stations = stations;
        this.filteredStations = new ArrayList<>(stations);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_station, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Station station = filteredStations.get(position);
        holder.textName.setText(station.getName());
        holder.textFreq.setText(station.getFreq());
        holder.textType.setText(station.getType().toUpperCase() + " • LIVE");

        // โหลดโลโก้จากอินเทอร์เน็ตด้วย Glide
        Glide.with(holder.itemView.getContext())
                .load(station.getLogoUrl())
                .placeholder(android.R.drawable.ic_menu_report_image) // รูปทดแทนตอนที่ยังโหลดไม่เสร็จ
                .into(holder.imageLogo);

        // ไฮไลท์การ์ดที่ถูกเลือกเล่น
        if (selectedPosition == position) {
            holder.itemView.setBackgroundColor(0xFFE8F5E9); // สีเขียวอ่อนๆ
        } else {
            holder.itemView.setBackgroundColor(0xFFFFFFFF); // สีขาวปกติ
        }

        holder.itemView.setOnClickListener(v -> {
            int prevSelected = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(prevSelected);
            notifyItemChanged(selectedPosition);
            listener.onStationClick(station, selectedPosition);
        });
    }

    @Override
    public int getItemCount() {
        return filteredStations.size();
    }

    public void filter(String query) {
        filteredStations.clear();
        if (query.isEmpty()) {
            filteredStations.addAll(stations);
        } else {
            for (Station s : stations) {
                if (s.getName().toLowerCase().contains(query.toLowerCase()) ||
                        s.getFreq().toLowerCase().contains(query.toLowerCase())) {
                    filteredStations.add(s);
                }
            }
        }
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageLogo;
        TextView textName, textFreq, textType;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageLogo = itemView.findViewById(R.id.imageLogo);
            textName = itemView.findViewById(R.id.textName);
            textFreq = itemView.findViewById(R.id.textFreq);
            textType = itemView.findViewById(R.id.textType);
        }
    }
}
