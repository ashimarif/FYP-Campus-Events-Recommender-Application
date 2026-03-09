package com.example.projectfyp;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.projectfyp.model.User;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class EditProfileActivity extends AppCompatActivity {

    private static final String TAG = "EditProfileActivity";

    // UI
    TextView emailTextView, studentIdTextView;
    EditText usernameEditText, passwordEditText, currentPasswordEditText; // Added currentPassword
    Button saveButton;
    ProgressBar progressBar;

    // Firebase
    FirebaseAuth fAuth;
    DatabaseReference userRef;
    FirebaseUser currentUser;
    String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // Connect Views
        emailTextView = findViewById(R.id.emailTextView);
        studentIdTextView = findViewById(R.id.studentIdTextView);
        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        currentPasswordEditText = findViewById(R.id.currentPasswordEditText); // NEW
        saveButton = findViewById(R.id.saveButton);
        progressBar = findViewById(R.id.progressBar);

        // Initialize Firebase
        fAuth = FirebaseAuth.getInstance();
        currentUser = fAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Error: Not logged in.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        userId = currentUser.getUid();
        userRef = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(userId);

        // Load existing user data
        loadUserData();

        // Save Button
        saveButton.setOnClickListener(v -> saveProfileChanges());
    }

    private void loadUserData() {
        progressBar.setVisibility(View.VISIBLE);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    emailTextView.setText(user.getEmail());
                    studentIdTextView.setText(user.getStudentId());
                    usernameEditText.setText(user.getUsername());
                } else {
                    Toast.makeText(EditProfileActivity.this, "Could not load profile data.", Toast.LENGTH_SHORT).show();
                }
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(EditProfileActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfileChanges() {
        String newUsername = usernameEditText.getText().toString().trim();
        String newPassword = passwordEditText.getText().toString().trim();
        String currentPassword = currentPasswordEditText.getText().toString().trim();

        // --- Validation ---
        if (TextUtils.isEmpty(newUsername)) {
            usernameEditText.setError("Username is required.");
            return;
        }

        // If user is trying to change password
        if (!newPassword.isEmpty()) {
            if (currentPassword.isEmpty()) {
                currentPasswordEditText.setError("Required to change password");
                return;
            }
            if (newPassword.length() < 6) {
                passwordEditText.setError("Password must be at least 6 characters.");
                return;
            }
        }

        progressBar.setVisibility(View.VISIBLE);

        // --- SCENARIO 1: Changing Password ---
        if (!newPassword.isEmpty()) {
            // We must Re-Authenticate first
            AuthCredential credential = EmailAuthProvider.getCredential(currentUser.getEmail(), currentPassword);

            currentUser.reauthenticate(credential).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    // Password matches -> Update Password
                    currentUser.updatePassword(newPassword).addOnCompleteListener(pwdTask -> {
                        if (pwdTask.isSuccessful()) {
                            // Password updated -> Now update Username in DB
                            updateUsernameInDatabase(newUsername, true);
                        } else {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(EditProfileActivity.this, "Error updating password: " + pwdTask.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    // Password incorrect
                    progressBar.setVisibility(View.GONE);
                    currentPasswordEditText.setError("Incorrect Password");
                    Toast.makeText(EditProfileActivity.this, "Incorrect Current Password", Toast.LENGTH_SHORT).show();
                }
            });
        }
        // --- SCENARIO 2: Only Changing Username ---
        else {
            updateUsernameInDatabase(newUsername, false);
        }
    }

    private void updateUsernameInDatabase(String newUsername, boolean passwordChanged) {
        userRef.child("username").setValue(newUsername).addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                String msg = passwordChanged ? "Profile and Password Updated!" : "Profile Updated!";
                Toast.makeText(EditProfileActivity.this, msg, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(EditProfileActivity.this, "Error updating username in DB.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}