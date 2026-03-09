package com.example.projectfyp.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectfyp.R;
import com.example.projectfyp.model.Event;

import java.util.List;

public class PastEventAdapter extends RecyclerView.Adapter<PastEventAdapter.ViewHolder> {

    Context context;
    List<Event> eventList;
    List<String> selectedIds; // This stores the IDs user checked

    public PastEventAdapter(Context context, List<Event> eventList, List<String> selectedIds) {
        this.context = context;
        this.eventList = eventList;
        this.selectedIds = selectedIds;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_past_event_check, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event event = eventList.get(position);

        holder.eventName.setText(event.getEventName());
        holder.eventDate.setText(event.getEventDate());

        // Remove listener to prevent bugs while scrolling
        holder.checkBox.setOnCheckedChangeListener(null);

        // Set state based on whether this ID is in our list
        holder.checkBox.setChecked(selectedIds.contains(event.getEventId()));

        // Add Logic: When clicked, add or remove ID from list
        holder.checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    selectedIds.add(event.getEventId());
                } else {
                    selectedIds.remove(event.getEventId());
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return eventList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView eventName, eventDate;
        CheckBox checkBox;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            eventName = itemView.findViewById(R.id.tvEventName);
            eventDate = itemView.findViewById(R.id.tvEventDate);
            checkBox = itemView.findViewById(R.id.cbAttended);
        }
    }
}