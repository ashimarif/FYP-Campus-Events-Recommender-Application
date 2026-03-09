package com.example.projectfyp.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectfyp.EventDetailsActivity;
import com.example.projectfyp.R;
import com.example.projectfyp.model.Event;

import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    Context context;
    List<Event> eventList;

    // Constructor
    public EventAdapter(Context context, List<Event> eventList) {
        this.context = context;
        this.eventList = eventList;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the item_event.xml layout for each row
        View view = LayoutInflater.from(context).inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        // Get the event for the current row
        Event event = eventList.get(position);

        // Bind the event data to the TextViews in the layout
        holder.eventNameTextView.setText(event.getEventName());
        holder.eventDateTextView.setText(event.getEventDate());
        holder.eventLocationTextView.setText(event.getLocation());

        // --- TRANSPARENCY LOGIC ---
        // Display reason if it exists
        if (event.getRecommendationReason() != null && !event.getRecommendationReason().isEmpty()) {
            holder.recommendationReasonTextView.setVisibility(View.VISIBLE);
            holder.recommendationReasonTextView.setText(event.getRecommendationReason());
        } else {
            holder.recommendationReasonTextView.setVisibility(View.GONE);
        }

        // Set an OnClickListener for the entire card item
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, EventDetailsActivity.class);
            intent.putExtra("EVENT_DETAILS", event);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return (eventList != null) ? eventList.size() : 0;
    }

    // This class holds the views for a single event row (ViewHolder pattern)
    public static class EventViewHolder extends RecyclerView.ViewHolder {
        TextView eventNameTextView, eventDateTextView, eventLocationTextView;
        // Add the Transparency TextView
        TextView recommendationReasonTextView;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            // Connect the TextViews from item_event.xml
            eventNameTextView = itemView.findViewById(R.id.eventNameTextView);
            eventDateTextView = itemView.findViewById(R.id.eventDateTextView);
            eventLocationTextView = itemView.findViewById(R.id.eventLocationTextView);

            // Connect the Transparency TextView
            recommendationReasonTextView = itemView.findViewById(R.id.recommendationReasonTextView);
        }
    }

    // Helper method to update the list in the adapter
    public void updateEvents(List<Event> newEventList) {
        this.eventList.clear();
        if (newEventList != null) {
            this.eventList.addAll(newEventList);
        }
        notifyDataSetChanged(); // Tell the RecyclerView to refresh
    }
}