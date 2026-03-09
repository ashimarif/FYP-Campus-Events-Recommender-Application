package com.example.projectfyp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

// Import the correct FloatingActionButton
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.example.projectfyp.model.Event;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class EventDetailsActivity extends AppCompatActivity {

    private static final String TAG = "EventDetailsActivity";

    // UI Views
    TextView eventNameTextView, eventDateTextView, locationTextView,
            organizerTextView, eventTypeTextView, costTextView,
            descriptionTextView, benefitsTextView;
    FloatingActionButton bookmarkFab;

    // Firebase
    DatabaseReference bookmarkRef;
    FirebaseAuth fAuth;

    // Data
    Event event;
    String userId;
    boolean isBookmarked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        // 1. Setup Toolbar (BackButton)
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Connect Views (Matching XML IDs exactly)
        eventNameTextView = findViewById(R.id.eventNameTextView);
        eventDateTextView = findViewById(R.id.eventDateTextView);
        locationTextView = findViewById(R.id.locationTextView);
        organizerTextView = findViewById(R.id.organizerTextView);
        costTextView = findViewById(R.id.costTextView);
        descriptionTextView = findViewById(R.id.descriptionTextView);
        benefitsTextView = findViewById(R.id.benefitsTextView);

        bookmarkFab = findViewById(R.id.bookmarkFab);

        // 3. Get Data from Intent
        // NOTE: This Key ("EXTRA_EVENT_OBJECT") must match what you sent from MainActivity/EventAdapter
        if (getIntent().hasExtra("EXTRA_EVENT_OBJECT")) {
            event = (Event) getIntent().getSerializableExtra("EXTRA_EVENT_OBJECT");
        } else {
            // Fallback for safety
            event = (Event) getIntent().getSerializableExtra("EVENT_DETAILS");
        }

        // 4. Check Authentication
        fAuth = FirebaseAuth.getInstance();
        if (fAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please log in to view details.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        userId = fAuth.getCurrentUser().getUid();

        // 5. Populate Data & Setup Firebase Logic
        if (event != null && event.getEventId() != null) {
            // Reference: /users/{userId}/bookmarks/{eventId}
            bookmarkRef = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app")
                    .getReference("users").child(userId).child("bookmarks").child(event.getEventId());

            populateEventDetails();
            checkIfBookmarked();

            bookmarkFab.setOnClickListener(v -> toggleBookmark());

        } else {
            Toast.makeText(this, "Error loading event.", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void populateEventDetails() {
        if (eventNameTextView != null) eventNameTextView.setText(event.getEventName());
        if (eventDateTextView != null) eventDateTextView.setText(event.getEventDate());
        if (locationTextView != null) locationTextView.setText(event.getLocation());
        if (organizerTextView != null) organizerTextView.setText(event.getOrganizer());
        if (descriptionTextView != null) descriptionTextView.setText(event.getEventDescription());

        // Format Cost
        if (costTextView != null) {
            String cost = event.getCostRM();
            if (cost == null || cost.isEmpty() || "0".equals(cost) || "Free".equalsIgnoreCase(cost)) {
                costTextView.setText("Free");
            } else {
                costTextView.setText("RM " + cost);
            }
        }

        // Format Benefits (Bulleted List)
        if (benefitsTextView != null && event.getBenefits() != null) {
            String formattedBenefits = event.getBenefits().replace(";", "\n• ");
            if (!formattedBenefits.startsWith("• ") && !formattedBenefits.isEmpty()) {
                formattedBenefits = "• " + formattedBenefits;
            }
            benefitsTextView.setText(formattedBenefits);
        }
    }

    private void checkIfBookmarked() {
        bookmarkRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.getValue(Boolean.class) != null && snapshot.getValue(Boolean.class)) {
                    isBookmarked = true;
                    // Use Filled Bookmark Icon
                    bookmarkFab.setImageResource(R.drawable.ic_bookmark_border);
                } else {
                    isBookmarked = false;
                    // Use Outline Bookmark Icon
                    bookmarkFab.setImageResource(R.drawable.ic_bookmark_border);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Database error: " + error.getMessage());
            }
        });
    }

    private void toggleBookmark() {
        if (isBookmarked) {
            // Remove
            bookmarkRef.removeValue().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(EventDetailsActivity.this, "Bookmark removed", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Add
            bookmarkRef.setValue(true).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(EventDetailsActivity.this, "Event saved!", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}