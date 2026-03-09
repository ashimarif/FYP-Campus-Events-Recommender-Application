package com.example.projectfyp.admin;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectfyp.R;
import com.example.projectfyp.adapter.AdminEventAdapter;
import com.example.projectfyp.auth.LoginActivity;
import com.example.projectfyp.model.Event;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AdminDashboardActivity extends AppCompatActivity implements AdminEventAdapter.OnEventClickListener {

    private static final String TAG = "AdminDashboardActivity";
    private static final String RTDB_URL = "https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app";
    public static final String EXTRA_EVENT_OBJECT = "EXTRA_EVENT_OBJECT";

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference eventsRef;
    private DatabaseReference adminsRef;
    private String currentAdminId;

    // UI Components
    private RecyclerView recyclerView;
    private AdminEventAdapter adapter;
    private List<Event> eventList;
    private ProgressBar progressBar;
    private FloatingActionButton addEventFab;
    private ImageButton logoutButton;
    private ImageButton profileButton; // <--- NEW: Added Profile Button
    private TextView adminWelcomeText;
    private TextView noEventsText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        // 1. Init Firebase
        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            logout(); // Safety check
            return;
        }
        currentAdminId = currentUser.getUid();

        eventsRef = FirebaseDatabase.getInstance(RTDB_URL).getReference("events");
        adminsRef = FirebaseDatabase.getInstance(RTDB_URL).getReference("admins");

        // 2. Init Views
        recyclerView = findViewById(R.id.adminEventsRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        addEventFab = findViewById(R.id.addEventFab);
        logoutButton = findViewById(R.id.logoutButton);
        profileButton = findViewById(R.id.profileButton); // <--- NEW: Initialize Profile Button
        adminWelcomeText = findViewById(R.id.adminWelcomeText);
        noEventsText = findViewById(R.id.noEventsText);

        // 3. Setup RecyclerView
        eventList = new ArrayList<>();
        adapter = new AdminEventAdapter(this, eventList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // 4. Listeners
        addEventFab.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, AddEditEventActivity.class);
            startActivity(intent);
        });

        // <--- NEW: Profile Button Listener
        profileButton.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, AdminProfileActivity.class);
            startActivity(intent);
        });

        logoutButton.setOnClickListener(v -> logout());

        // 5. Load Data
        fetchAdminProfile(); // Get name
        fetchMyEvents();     // Get filtered events
    }

    /**
     * Fetches the Admin's name from the 'admins' node to display "Welcome, [Name]"
     */
    private void fetchAdminProfile() {
        adminsRef.child(currentAdminId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Try to get "name" first, fallback to "username"
                    String name = snapshot.child("name").getValue(String.class);
                    if (name == null) {
                        name = snapshot.child("username").getValue(String.class);
                    }

                    if (name != null) {
                        adminWelcomeText.setText("Welcome, " + name);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Failed to fetch admin profile: " + error.getMessage());
            }
        });
    }

    /**
     * Fetches ONLY the events created by this specific admin
     */
    private void fetchMyEvents() {
        progressBar.setVisibility(View.VISIBLE);

        // --- FILTER QUERY ---
        // "Select * from events where uploadedBy == currentAdminId"
        Query query = eventsRef.orderByChild("uploadedBy").equalTo(currentAdminId);

        query.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                eventList.clear();

                if (snapshot.exists()) {
                    for (DataSnapshot eventSnapshot : snapshot.getChildren()) {
                        Event event = eventSnapshot.getValue(Event.class);
                        if (event != null) {
                            event.setEventId(eventSnapshot.getKey());
                            eventList.add(event);
                        }
                    }
                }

                // Reverse to show newest added first
                Collections.reverse(eventList);

                // Update UI based on results
                if (eventList.isEmpty()) {
                    noEventsText.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    noEventsText.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }

                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
                Log.d(TAG, "Events fetched: " + eventList.size());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Failed to load events: " + error.getMessage());
                Toast.makeText(AdminDashboardActivity.this, "Failed to load events.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onEventClick(Event event) {
        // Pass the event object to the Edit screen
        Intent intent = new Intent(AdminDashboardActivity.this, AddEditEventActivity.class);
        intent.putExtra(EXTRA_EVENT_OBJECT, event);
        startActivity(intent);
    }

    private void logout() {
        mAuth.signOut();
        Toast.makeText(this, "Logged out successfully.", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}