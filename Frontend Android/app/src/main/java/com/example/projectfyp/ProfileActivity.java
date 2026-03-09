package com.example.projectfyp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.projectfyp.auth.ChooseInterestActivity;
import com.example.projectfyp.auth.LoginActivity;
import com.example.projectfyp.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class ProfileActivity extends AppCompatActivity {

    private static final String TAG = "ProfileActivity";

    // UI
    TextView usernameTextView, emailTextView, studentIdTextView;
    Button changeInterestButton, editProfileButton, logoutButton;
    Button bookmarksButton;
    ProgressBar progressBar;

    // Firebase
    FirebaseAuth fAuth;
    DatabaseReference userRef;
    String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Add a back button to the ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("My Profile");
        }

        // Connect Views
        usernameTextView = findViewById(R.id.usernameTextView);
        emailTextView = findViewById(R.id.emailTextView);
        studentIdTextView = findViewById(R.id.studentIdTextView);
        changeInterestButton = findViewById(R.id.changeInterestButton);
        editProfileButton = findViewById(R.id.editProfileButton);
        logoutButton = findViewById(R.id.logoutButton);
        progressBar = findViewById(R.id.progressBar);
        bookmarksButton = findViewById(R.id.bookmarksButton);

        // Initialize Firebase
        fAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = fAuth.getCurrentUser();

        if (currentUser == null) {
            // Not logged in, send to login
            Toast.makeText(this, "Not logged in!", Toast.LENGTH_SHORT).show();
            goToLogin();
            return;
        }

        userId = currentUser.getUid();
        userRef = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(userId);

        // Load user data
        loadUserProfile();

        // --- Click Listeners ---

        bookmarksButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, BookmarkedEventsActivity.class);
            startActivity(intent);
        });

        changeInterestButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ChooseInterestActivity.class);
            // SEND THE SIGNAL
            intent.putExtra("IS_EDIT_MODE", true);
            startActivity(intent);
        });

        // --- *** THIS IS THE UPDATE *** ---
        editProfileButton.setOnClickListener(v -> {
            // Open the EditProfileActivity
            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            startActivity(intent);
        });
        // --- *** END OF UPDATE *** ---

        logoutButton.setOnClickListener(v -> logoutUser());
    }

    private void loadUserProfile() {
        progressBar.setVisibility(View.VISIBLE);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    usernameTextView.setText(user.getUsername());
                    emailTextView.setText(user.getEmail());
                    studentIdTextView.setText(user.getStudentId());
                } else {
                    Toast.makeText(ProfileActivity.this, "Could not load profile.", Toast.LENGTH_SHORT).show();
                }
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Failed to load user profile: ", error.toException());
                Toast.makeText(ProfileActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- *** ADD THIS METHOD *** ---
    // onResume is called when the user presses "back" from EditProfileActivity
    // This will refresh the username on the profile screen if it was changed.
    @Override
    protected void onResume() {
        super.onResume();
        // Reload user data in case it was changed
        if (userId != null) {
            loadUserProfile();
        }
    }
    // --- *** END OF ADDITION *** ---

    @Override
    public boolean onSupportNavigateUp() {
        finish(); // Close this activity and go back to MainActivity
        return true;
    }

    private void logoutUser() {
        fAuth.signOut();
        Toast.makeText(this, "Logged out.", Toast.LENGTH_SHORT).show();
        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}