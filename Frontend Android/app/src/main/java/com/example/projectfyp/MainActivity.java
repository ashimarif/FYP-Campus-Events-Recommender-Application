package com.example.projectfyp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView; // Correct type for ShapeableImageView
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.projectfyp.adapter.EventAdapter;
import com.example.projectfyp.auth.LoginActivity;
// Note: ProfileActivity & SearchActivity are in the same package, so no import needed
import com.example.projectfyp.model.Event;
import com.example.projectfyp.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // UI Elements
    ImageView mProfileButton;
    TextView mWelcomeTextView;
    RecyclerView mEventsRecyclerView;
    ProgressBar mProgressBar;
    CardView mSearchCardView;

    // Firebase
    FirebaseAuth fAuth;
    FirebaseDatabase fDatabase;
    DatabaseReference userRef;
    DatabaseReference eventsRef;
    String userId;

    // RecyclerView components
    EventAdapter eventAdapter;
    List<Event> fullEventList;

    // Networking
    RequestQueue requestQueue;
    // IP 10.0.2.2 accesses the computer's localhost from the Emulator
    final String FLASK_API_URL = "http://192.168.1.8:5000/recommend";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Initialize Firebase
        fAuth = FirebaseAuth.getInstance();
        fDatabase = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app");
        eventsRef = fDatabase.getReference("events");

        // 2. Initialize UI Elements
        mProfileButton = findViewById(R.id.profileButton);
        mWelcomeTextView = findViewById(R.id.welcomeTextView);
        mEventsRecyclerView = findViewById(R.id.eventsRecyclerView);
        mProgressBar = findViewById(R.id.progressBar);
        mSearchCardView = findViewById(R.id.searchCardView);

        requestQueue = Volley.newRequestQueue(this);

        // 3. Setup RecyclerView
        mEventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        fullEventList = new ArrayList<>();
        eventAdapter = new EventAdapter(this, fullEventList);
        mEventsRecyclerView.setAdapter(eventAdapter);

        // 4. Setup Click Listeners

        // Profile Button -> Opens Profile
        mProfileButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        // Search Bar -> Opens Search Activity (UPDATED)
        mSearchCardView.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SearchActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        FirebaseUser currentUser = fAuth.getCurrentUser();
        if (currentUser == null) {
            goToLogin();
            return;
        }

        userId = currentUser.getUid();
        userRef = fDatabase.getReference("users").child(userId);

        // Clear list to refresh data
        fullEventList.clear();
        eventAdapter.notifyDataSetChanged();

        fetchUserDataAndRecommendations(userId);
    }

    private void fetchUserDataAndRecommendations(String userId) {
        showLoading(true);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    // Only use getUsername() to match your User model
                    String name = user.getUsername();

                    if (name != null && !name.isEmpty()) {
                        mWelcomeTextView.setText("Welcome Back, " + name);
                    } else {
                        mWelcomeTextView.setText("Welcome Back!");
                    }
                }
                callRecommendationAPI(userId);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                mWelcomeTextView.setText("Welcome Back!");
                callRecommendationAPI(userId);
            }
        });
    }

    private void callRecommendationAPI(String userId) {
        String url = FLASK_API_URL + "?uid=" + userId;

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest
                (Request.Method.GET, url, null, response -> {
                    try {
                        JSONArray recommendedArray = response.getJSONArray("recommendations");

                        if (recommendedArray.length() == 0) {
                            Toast.makeText(MainActivity.this, "No recommendations available.", Toast.LENGTH_SHORT).show();
                            showLoading(false);
                            return;
                        }
                        fetchRecommendedEventsWithReasons(recommendedArray);

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing JSON", e);
                        showLoading(false);
                    }
                }, error -> {
                    Log.e(TAG, "API call failed: " + error.toString());
                    Toast.makeText(MainActivity.this, "Network error. Showing all events.", Toast.LENGTH_SHORT).show();
                    showLoading(false);
                });

        jsonObjectRequest.setShouldCache(false);
        requestQueue.add(jsonObjectRequest);
    }

    private void fetchRecommendedEventsWithReasons(JSONArray jsonArray) {
        fullEventList.clear();
        // Create empty slots to maintain order
        for (int k = 0; k < jsonArray.length(); k++) fullEventList.add(null);

        final int totalEventsToFetch = jsonArray.length();
        final int[] eventsFetchedCounter = {0};

        for (int i = 0; i < totalEventsToFetch; i++) {
            final int currentIndex = i;
            try {
                JSONObject item = jsonArray.getJSONObject(i);
                String eventId = item.getString("id");
                String reason = item.getString("reason");

                eventsRef.child(eventId).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Event event = snapshot.getValue(Event.class);
                        if (event != null) {
                            event.setEventId(snapshot.getKey());
                            event.setRecommendationReason(reason);
                            // Insert at the specific index to match Python's ranking
                            fullEventList.set(currentIndex, event);
                        }
                        eventsFetchedCounter[0]++;
                        checkIfAllEventsFetched(eventsFetchedCounter[0], totalEventsToFetch);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        eventsFetchedCounter[0]++;
                        checkIfAllEventsFetched(eventsFetchedCounter[0], totalEventsToFetch);
                    }
                });
            } catch (JSONException e) {
                eventsFetchedCounter[0]++;
                checkIfAllEventsFetched(eventsFetchedCounter[0], totalEventsToFetch);
            }
        }
    }

    private void checkIfAllEventsFetched(int fetchedCount, int totalToFetch) {
        if (fetchedCount == totalToFetch) {
            // Remove any nulls (failed loads)
            fullEventList.removeAll(Collections.singleton(null));
            runOnUiThread(() -> {
                eventAdapter.notifyDataSetChanged();
                showLoading(false);
            });
        }
    }

    private void showLoading(boolean isLoading) {
        runOnUiThread(() -> {
            mProgressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });
    }

    private void goToLogin() {
        Intent intent = new Intent(getApplicationContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}