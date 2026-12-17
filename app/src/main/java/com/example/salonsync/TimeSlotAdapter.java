package com.example.salonsync;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import java.util.List;

public class TimeSlotAdapter extends RecyclerView.Adapter<TimeSlotAdapter.TimeSlotViewHolder> {

    private List<TimeSlot> timeSlots;
    private OnTimeSlotClickListener listener;

    public interface OnTimeSlotClickListener {
        void onTimeSlotClick(TimeSlot timeSlot);
    }

    public TimeSlotAdapter(List<TimeSlot> timeSlots, OnTimeSlotClickListener listener) {
        this.timeSlots = timeSlots;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TimeSlotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_time_slot, parent, false);
        return new TimeSlotViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeSlotViewHolder holder, int position) {
        TimeSlot slot = timeSlots.get(position);
        holder.tvTime.setText(slot.getChairs() == 1
                ? Schedule.format(slot.getStart()) + "\n1 chair left"
                : Schedule.format(slot.getStart()));

        int ink = holder.itemView.getContext().getColor(R.color.ink);
        holder.tvTime.setTextColor(slot.isSelected() ? Color.WHITE : ink);
        holder.cardView.setCardBackgroundColor(slot.isSelected() ? ink : Color.WHITE);
        holder.cardView.setStrokeColor(slot.isSelected() ? ink
                : holder.itemView.getContext().getColor(R.color.outline));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTimeSlotClick(slot);
            }
        });
    }

    @Override
    public int getItemCount() {
        return timeSlots.size();
    }

    public static class TimeSlotViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime;
        MaterialCardView cardView;

        public TimeSlotViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvTime);
            cardView = (MaterialCardView) itemView;
        }
    }
}