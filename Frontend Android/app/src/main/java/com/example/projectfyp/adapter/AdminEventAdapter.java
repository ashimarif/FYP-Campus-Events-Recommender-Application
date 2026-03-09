package com.example.projectfyp.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectfyp.R;
import com.example.projectfyp.model.Event;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminEventAdapter extends RecyclerView.Adapter<AdminEventAdapter.ViewHolder> {

    private Context context;
    private List<Event> eventList;
    private OnEventClickListener listener;

    // Interface to handle clicks
    public interface OnEventClickListener {
        void onEventClick(Event event);
    }

    public AdminEventAdapter(Context context, List<Event> eventList, OnEventClickListener listener) {
        this.context = context;
        this.eventList = eventList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // --- CRITICAL CHANGE: Point to the NEW 'item_admin_event' layout ---
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_event, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event event = eventList.get(position);

        // 1. Basic Details
        holder.tvName.setText(event.getEventName());
        holder.tvLocation.setText(event.getLocation());
        holder.tvCategory.setText(event.getEventCategory());

        // 2. Cost Logic (Coloring)
        String cost = event.getCostRM();
        if (cost == null || cost.isEmpty()) cost = "Free";

        if ("Free".equalsIgnoreCase(cost) || "0".equals(cost)) {
            holder.tvCost.setText("Free");
            holder.tvCost.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.tvCost.setText("RM " + cost);
            holder.tvCost.setTextColor(context.getResources().getColor(android.R.color.black));
        }

        // 3. Date Parsing Logic (Split "25/12/2023" -> "25" and "DEC")
        try {
            // Adjust "dd/MM/yyyy" if your database uses "yyyy-MM-dd"
            SimpleDateFormat inputFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Date date = inputFormat.parse(event.getEventDate());

            if (date != null) {
                SimpleDateFormat dayFormat = new SimpleDateFormat("dd", Locale.getDefault());
                SimpleDateFormat monthFormat = new SimpleDateFormat("MMM", Locale.getDefault());

                holder.tvDateDay.setText(dayFormat.format(date));
                holder.tvDateMonth.setText(monthFormat.format(date).toUpperCase());
            }
        } catch (ParseException e) {
            // Fallback if date is invalid
            holder.tvDateDay.setText("??");
            holder.tvDateMonth.setText("---");
        }

        // 4. Click Listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEventClick(event);
            }
        });
    }

    @Override
    public int getItemCount() {
        return eventList.size();
    }

    /**
     * ViewHolder linked to item_admin_event.xml
     */
    public class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvDateDay, tvDateMonth, tvName, tvLocation, tvCategory, tvCost;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            // These IDs MUST match what is in item_admin_event.xml
            tvDateDay = itemView.findViewById(R.id.tvEventDate);
            tvDateMonth = itemView.findViewById(R.id.tvEventMonth);
            tvName = itemView.findViewById(R.id.tvEventName);
            tvLocation = itemView.findViewById(R.id.tvEventLocation);
            tvCategory = itemView.findViewById(R.id.tvEventCategory);
            tvCost = itemView.findViewById(R.id.tvEventCost);
        }
    }
}