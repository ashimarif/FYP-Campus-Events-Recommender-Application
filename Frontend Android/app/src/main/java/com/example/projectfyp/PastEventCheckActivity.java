package com.example.projectfyp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log; // Added for debugging
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectfyp.adapter.PastEventAdapter;
import com.example.projectfyp.model.Event;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PastEventCheckActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    Button btnSubmit;
    List<Event> pastEventList;
    List<String> selectedEventIds;
    ArrayList<String> userInterests; // Passed from previous screen

    DatabaseReference dbRef;
    String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_past_event_check);

        recyclerView = findViewById(R.id.pastEventsRecyclerView);
        btnSubmit = findViewById(R.id.btnSubmitAttendance);

        pastEventList = new ArrayList<>();
        selectedEventIds = new ArrayList<>();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        dbRef = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app").getReference();

        // GET INTERESTS PASSED FROM PREVIOUS SCREEN
        userInterests = getIntent().getStringArrayListExtra("USER_INTERESTS");
        if(userInterests == null) userInterests = new ArrayList<>();

        loadRelevantPastEvents();

        btnSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAttendanceAndFinish();
            }
        });
    }

    private void loadRelevantPastEvents() {
        // DEBUG: See what keywords were received
        if (userInterests != null) {
            Log.d("DEBUG_PAST", "Received Keywords: " + userInterests.toString());
        }

        dbRef.child("events").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                pastEventList.clear();

                // Use today's date to filter out future events
                Date today = new Date();

                for (DataSnapshot shot : snapshot.getChildren()) {
                    Event event = shot.getValue(Event.class);
                    if (event != null) {
                        event.setEventId(shot.getKey());

                        // 1. DATE CHECK (Must be in the past)
                        Date eventDate = parseDate(event.getEventDate());

                        // Skip invalid dates or Future events
                        if (eventDate == null || eventDate.after(today)) {
                            continue;
                        }

                        // 2. SMART INTEREST CHECK (Split Logic)
                        boolean isRelevant = false;

                        // Combine name and tags into one text block for searching
                        String eventText = (event.getEventName() + " " + event.getTagsKeyword()).toLowerCase();

                        for (String interestString : userInterests) {
                            // SPLIT the long string into individual words
                            // e.g., "Workshop Training Hands-on" becomes ["Workshop", "Training", "Hands-on"]
                            String[] keywords = interestString.split(" ");

                            for (String keyword : keywords) {
                                // Check if event contains this specific word (ignore very short words)
                                if (keyword.length() > 2 && eventText.contains(keyword.toLowerCase())) {
                                    isRelevant = true;
                                    break; // Match found!
                                }
                            }
                            if (isRelevant) break;
                        }

                        if (isRelevant) {
                            pastEventList.add(event);
                        }
                    }
                }

                Log.d("DEBUG_PAST", "Found " + pastEventList.size() + " matching past events.");
                PastEventAdapter adapter = new PastEventAdapter(PastEventCheckActivity.this, pastEventList, selectedEventIds);
                recyclerView.setAdapter(adapter);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("DEBUG_PAST", "Database Error: " + error.getMessage());
            }
        });
    }

    private void saveAttendanceAndFinish() {
        // Save to Firebase: users/uid/attended_events/eventID = true
        for (String eid : selectedEventIds) {
            dbRef.child("users").child(userId).child("attended_events").child(eid).setValue(true);
        }

        Toast.makeText(this, "Profile Updated!", Toast.LENGTH_SHORT).show();

        // Navigate to Dashboard
        startActivity(new Intent(getApplicationContext(), MainActivity.class));
        finish();
    }

    private Date parseDate(String dateStr) {
        String[] formats = {"dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy"};
        for (String fmt : formats) {
            try {
                return new SimpleDateFormat(fmt, Locale.getDefault()).parse(dateStr);
            } catch (ParseException e) { continue; }
        }
        return null;
    }
}