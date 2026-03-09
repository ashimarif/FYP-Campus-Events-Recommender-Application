package com.example.projectfyp.admin;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.projectfyp.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class AdminProfileActivity extends AppCompatActivity {

    private static final String RTDB_URL = "https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app";

    // Firebase
    private FirebaseAuth mAuth;
    private DatabaseReference adminRef;
    private FirebaseUser currentUser;

    // UI
    private TextView emailTextView;
    private TextInputEditText nameEditText, currentPasswordEditText, newPasswordEditText;
    private MaterialButton saveButton;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_profile);

        // Init Firebase
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            finish(); // Go back if no user
            return;
        }

        adminRef = FirebaseDatabase.getInstance(RTDB_URL).getReference("admins").child(currentUser.getUid());

        // Init Views
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        emailTextView = findViewById(R.id.emailTextView);
        nameEditText = findViewById(R.id.nameEditText);
        currentPasswordEditText = findViewById(R.id.currentPasswordEditText);
        newPasswordEditText = findViewById(R.id.newPasswordEditText);
        saveButton = findViewById(R.id.saveButton);
        progressBar = findViewById(R.id.progressBar);

        // Load Data
        loadAdminProfile();

        // Save Listener
        saveButton.setOnClickListener(v -> validateAndSave());
    }

    private void loadAdminProfile() {
        // Set email directly from Auth (it's faster)
        emailTextView.setText(currentUser.getEmail());

        // Fetch Name from DB
        progressBar.setVisibility(View.VISIBLE);
        adminRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = snapshot.child("name").getValue(String.class);
                    // Fallback to "username" if "name" doesn't exist
                    if (name == null) name = snapshot.child("username").getValue(String.class);

                    if (name != null) {
                        nameEditText.setText(name);
                    }
                }
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void validateAndSave() {
        String newName = nameEditText.getText().toString().trim();
        String currentPass = currentPasswordEditText.getText().toString().trim();
        String newPass = newPasswordEditText.getText().toString().trim();

        if (TextUtils.isEmpty(newName)) {
            nameEditText.setError("Organizer name is required");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        // If user wants to change password
        if (!TextUtils.isEmpty(newPass)) {
            if (TextUtils.isEmpty(currentPass)) {
                progressBar.setVisibility(View.GONE);
                currentPasswordEditText.setError("Current password required to set a new one");
                return;
            }
            updateProfileWithPassword(newName, currentPass, newPass);
        } else {
            // Just updating the name
            updateNameOnly(newName);
        }
    }

    private void updateNameOnly(String newName) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", newName);
        // We also update "username" just to keep data consistent if your app uses both
        updates.put("username", newName);

        adminRef.updateChildren(updates).addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                Toast.makeText(AdminProfileActivity.this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                finish(); // Go back to dashboard
            } else {
                Toast.makeText(AdminProfileActivity.this, "Failed to update profile.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateProfileWithPassword(String newName, String currentPass, String newPass) {
        // Re-authenticate user first (Security requirement)
        AuthCredential credential = EmailAuthProvider.getCredential(currentUser.getEmail(), currentPass);

        currentUser.reauthenticate(credential).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // 1. Update Password
                currentUser.updatePassword(newPass).addOnCompleteListener(passTask -> {
                    if (passTask.isSuccessful()) {
                        // 2. Update Name in DB
                        updateNameOnly(newName);
                    } else {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(AdminProfileActivity.this, "Password update failed: " + passTask.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                progressBar.setVisibility(View.GONE);
                currentPasswordEditText.setError("Incorrect password");
                Toast.makeText(AdminProfileActivity.this, "Authentication failed", Toast.LENGTH_SHORT).show();
            }
        });
    }
}