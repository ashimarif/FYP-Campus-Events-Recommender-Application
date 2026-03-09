package com.example.projectfyp;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projectfyp.adapter.EventAdapter;
import com.example.projectfyp.model.Event;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class BookmarkedEventsActivity extends AppCompatActivity {

    private static final String TAG = "BookmarkedEvents";

    // UI
    RecyclerView bookmarksRecyclerView;
    ProgressBar progressBar;
    TextView noBookmarksTextView;

    // Firebase
    DatabaseReference bookmarksRef, eventsRef;
    FirebaseAuth fAuth;
    String userId;

    // Data
    EventAdapter eventAdapter;
    List<Event> bookmarkedEventList;
    List<String> bookmarkIds;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bookmarked_events);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("My Bookmarks");
        }

        // Init UI
        bookmarksRecyclerView = findViewById(R.id.bookmarksRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        noBookmarksTextView = findViewById(R.id.noBookmarksTextView);

        // Init RecyclerView
        bookmarkedEventList = new ArrayList<>();
        bookmarksRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        eventAdapter = new EventAdapter(this, bookmarkedEventList);
        bookmarksRecyclerView.setAdapter(eventAdapter);

        // Init Firebase
        fAuth = FirebaseAuth.getInstance();
        if (fAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Error: Not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        userId = fAuth.getCurrentUser().getUid();
        String dbUrl = "https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app";
        bookmarksRef = FirebaseDatabase.getInstance(dbUrl).getReference("users").child(userId).child("bookmarks");
        eventsRef = FirebaseDatabase.getInstance(dbUrl).getReference("events");

        // --- *** CHANGE *** ---
        // We will call loadBookmarkIds() from onResume() instead of here.
        // loadBookmarkIds();
        // --- *** END OF CHANGE *** ---
    }

    // --- *** NEW METHOD *** ---
    @Override
    protected void onResume() {
        super.onResume();
        // onResume() is called EVERY time the activity comes into the foreground
        // (including when you press "back" from the details screen).
        // This ensures the list is always fresh.
        loadBookmarkIds();
    }
    // --- *** END OF NEW METHOD *** ---

    // Step 1: Get the list of bookmarked Event IDs
    private void loadBookmarkIds() {
        progressBar.setVisibility(View.VISIBLE);
        noBookmarksTextView.setVisibility(View.GONE);
        bookmarksRecyclerView.setVisibility(View.GONE); // Hide old list while loading

        bookmarkIds = new ArrayList<>();

        bookmarksRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                bookmarkIds.clear();
                if (!snapshot.exists()) {
                    Log.d(TAG, "No bookmarks node found for user.");
                    progressBar.setVisibility(View.GONE);
                    noBookmarksTextView.setVisibility(View.VISIBLE);
                    bookmarksRecyclerView.setVisibility(View.GONE);
                    // Clear the list in the adapter just in case
                    bookmarkedEventList.clear();
                    eventAdapter.notifyDataSetChanged();
                    return;
                }

                for (DataSnapshot idSnapshot : snapshot.getChildren()) {
                    if (idSnapshot.getValue(Boolean.class) != null && idSnapshot.getValue(Boolean.class)) {
                        bookmarkIds.add(idSnapshot.getKey());
                    }
                }

                if (bookmarkIds.isEmpty()) {
                    progressBar.setVisibility(View.GONE);
                    noBookmarksTextView.setVisibility(View.VISIBLE);
                    bookmarksRecyclerView.setVisibility(View.GONE);
                    // Clear the list in the adapter
                    bookmarkedEventList.clear();
                    eventAdapter.notifyDataSetChanged();
                } else {
                    Log.d(TAG, "Found " + bookmarkIds.size() + " bookmarked event IDs.");
                    loadBookmarkedEventDetails();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(BookmarkedEventsActivity.this, "Failed to load bookmarks.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Step 2: For each ID, get the full Event details
    private void loadBookmarkedEventDetails() {
        bookmarkedEventList.clear(); // Clear the old list before loading new ones
        final int[] eventsFetchedCounter = {0};
        final int totalEventsToFetch = bookmarkIds.size();

        for (String eventId : bookmarkIds) {
            eventsRef.child(eventId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Event event = snapshot.getValue(Event.class);
                    if (event != null) {
                        event.setEventId(snapshot.getKey());
                        bookmarkedEventList.add(event);
                    } else {
                        Log.w(TAG, "Could not find event details for bookmarked ID: " + eventId);
                    }
                    eventsFetchedCounter[0]++;
                    checkIfAllBookmarksFetched(eventsFetchedCounter[0], totalEventsToFetch);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e(TAG, "Failed to get details for event ID: " + eventId, error.toException());
                    eventsFetchedCounter[0]++;
                    checkIfAllBookmarksFetched(eventsFetchedCounter[0], totalEventsToFetch);
                }
            });
        }
    }

    // Step 3: Check when all details are fetched, then update the UI
    private void checkIfAllBookmarksFetched(int fetchedCount, int totalToFetch) {
        if (fetchedCount == totalToFetch) {
            progressBar.setVisibility(View.GONE);
            if (bookmarkedEventList.isEmpty()) {
                noBookmarksTextView.setVisibility(View.VISIBLE);
                bookmarksRecyclerView.setVisibility(View.GONE);
            } else {
                noBookmarksTextView.setVisibility(View.GONE);
                bookmarksRecyclerView.setVisibility(View.VISIBLE); // Show the list
                eventAdapter.notifyDataSetChanged(); // Refresh the RecyclerView
                Log.d(TAG, "Successfully loaded " + bookmarkedEventList.size() + " event details.");
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
