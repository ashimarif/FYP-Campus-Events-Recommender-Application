package com.example.projectfyp;



import android.os.Bundle;

import android.text.Editable;

import android.text.TextWatcher;

import android.util.Log;

import android.view.View;

import android.widget.EditText;

import android.widget.ProgressBar;

import android.widget.TextView;

import android.widget.Toast;



import androidx.annotation.NonNull;

import androidx.appcompat.app.AppCompatActivity;

import androidx.recyclerview.widget.LinearLayoutManager;

import androidx.recyclerview.widget.RecyclerView;



import com.example.projectfyp.adapter.EventAdapter;

import com.example.projectfyp.model.Event;

import com.google.firebase.database.DataSnapshot;

import com.google.firebase.database.DatabaseError;

import com.google.firebase.database.DatabaseReference;

import com.google.firebase.database.FirebaseDatabase;

import com.google.firebase.database.ValueEventListener;



import java.util.ArrayList;

import java.util.List;



public class SearchActivity extends AppCompatActivity {



    private static final String TAG = "SearchActivity";



// UI

    EditText searchEditText;

    RecyclerView searchResultsRecyclerView;

    ProgressBar progressBar;

    TextView noResultsTextView;



// Firebase

    DatabaseReference eventsRef;



// Data

    EventAdapter eventAdapter;

    List<Event> allEventsList; // This will hold ALL 200+ events

    List<Event> filteredEventsList; // This will hold only the search results



    @Override

    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_search);



// Add a back button to the ActionBar

        if (getSupportActionBar() != null) {

            getSupportActionBar().setDisplayHomeAsUpEnabled(true);

            getSupportActionBar().setTitle("Search All Events");

        }



// Connect Views

        searchEditText = findViewById(R.id.searchEditText);

        searchResultsRecyclerView = findViewById(R.id.searchResultsRecyclerView);

        progressBar = findViewById(R.id.progressBar);

        noResultsTextView = findViewById(R.id.noResultsTextView);



// Init Firebase

        String dbUrl = "https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app";

        eventsRef = FirebaseDatabase.getInstance(dbUrl).getReference("events");



// Init lists and RecyclerView

        allEventsList = new ArrayList<>();

        filteredEventsList = new ArrayList<>();

        searchResultsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

// We can reuse the same EventAdapter, pointing it to the filtered list

        eventAdapter = new EventAdapter(this, filteredEventsList);

        searchResultsRecyclerView.setAdapter(eventAdapter);



// Start loading all events

        fetchAllEvents();



// Start listening for search text changes

        setupSearchListener();

    }



    /**

     * Fetches ALL events from Firebase ONE time.

     */

    private void fetchAllEvents() {

        progressBar.setVisibility(View.VISIBLE);

        noResultsTextView.setVisibility(View.GONE);

        Log.d(TAG, "Fetching all events from Firebase...");



        eventsRef.addListenerForSingleValueEvent(new ValueEventListener() {

            @Override

            public void onDataChange(@NonNull DataSnapshot snapshot) {

                allEventsList.clear();

                if (!snapshot.exists()) {

                    Log.w(TAG, "No events found in /events node.");

                    progressBar.setVisibility(View.GONE);

                    return;

                }



// Loop through all events and add them to our master list

                for (DataSnapshot eventSnapshot : snapshot.getChildren()) {

                    Event event = eventSnapshot.getValue(Event.class);

                    if (event != null) {

                        event.setEventId(eventSnapshot.getKey()); // Set the event ID

                        allEventsList.add(event);

                    }

                }

                Log.d(TAG, "Successfully fetched " + allEventsList.size() + " events.");

                progressBar.setVisibility(View.GONE);

// Now that we have all events, we can show initial results

// (which will be empty until the user types)

                filterEvents(searchEditText.getText().toString());

            }



            @Override

            public void onCancelled(@NonNull DatabaseError error) {

                progressBar.setVisibility(View.GONE);

                Log.e(TAG, "Failed to fetch all events: ", error.toException());

                Toast.makeText(SearchActivity.this, "Error loading events.", Toast.LENGTH_SHORT).show();

            }

        });

    }



    /**

     * Sets up the TextWatcher to listen for user typing in the search bar.

     */

    private void setupSearchListener() {

        searchEditText.addTextChangedListener(new TextWatcher() {

            @Override

            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

// Not needed

            }



            @Override

            public void onTextChanged(CharSequence s, int start, int before, int count) {

// Filter the list every time the user types a letter

                filterEvents(s.toString());

            }



            @Override

            public void afterTextChanged(Editable s) {

// Not needed

            }

        });

    }



    /**

     * Filters the 'allEventsList' based on the query and updates the adapter.

     */

    private void filterEvents(String query) {

        filteredEventsList.clear(); // Clear the old results

        String lowerCaseQuery = query.toLowerCase().trim();



        if (lowerCaseQuery.isEmpty()) {

// If the search bar is empty, show no results

            noResultsTextView.setVisibility(View.GONE);

            searchResultsRecyclerView.setVisibility(View.VISIBLE);

        } else {

// Loop through the master list of all events

            for (Event event : allEventsList) {

// Check if the event name contains the query

                if (event.getEventName() != null && event.getEventName().toLowerCase().contains(lowerCaseQuery)) {

                    filteredEventsList.add(event);

                }

            }



// Show/hide "No results" message

            if (filteredEventsList.isEmpty()) {

                noResultsTextView.setVisibility(View.VISIBLE);

                searchResultsRecyclerView.setVisibility(View.GONE);

            } else {

                noResultsTextView.setVisibility(View.GONE);

                searchResultsRecyclerView.setVisibility(View.VISIBLE);

            }

        }



// Tell the adapter to refresh the list on screen

        eventAdapter.notifyDataSetChanged();

    }



// Handle the back button click in the ActionBar

    @Override

    public boolean onSupportNavigateUp() {

        finish(); // Close this activity and go back

        return true;

    }

}