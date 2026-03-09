package com.example.projectfyp.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.projectfyp.R;
import com.example.projectfyp.auth.LoginActivity; // Link to Student Login
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AdminLoginActivity extends AppCompatActivity {

    // IMPORTANT: Use your specific Regional URL
    private static final String RTDB_URL = "https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app";

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    private TextInputEditText emailEditText, passwordEditText;
    private MaterialButton loginButton;
    private TextView studentLoginTextView;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        // 1. Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance(RTDB_URL).getReference();

        // 2. Initialize Views
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        progressBar = findViewById(R.id.progressBar);
        studentLoginTextView = findViewById(R.id.studentLoginTextView);

        // 3. Listeners
        loginButton.setOnClickListener(v -> attemptLogin());

        // Button to switch back to Student Login
        studentLoginTextView.setOnClickListener(v -> {
            Intent intent = new Intent(AdminLoginActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void attemptLogin() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password.", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        // A. Authenticate Email/Password
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // B. If Auth success, check Authorization in Database
                        checkAdminAuthorization(mAuth.getCurrentUser());
                    } else {
                        setLoading(false);
                        Toast.makeText(AdminLoginActivity.this, "Login Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void checkAdminAuthorization(FirebaseUser user) {
        String userId = user.getUid();

        // Check path: admins / UID
        DatabaseReference adminRef = mDatabase.child("admins").child(userId);

        adminRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                setLoading(false);

                // --- CRITICAL CHECK ---
                // We just check if the node EXISTS.
                if (dataSnapshot.exists()) {
                    // Valid Admin -> Go to Dashboard
                    navigateToAdminDashboard();
                } else {
                    // Invalid -> Sign out
                    Toast.makeText(AdminLoginActivity.this, "Access Denied: You are not an Admin.", Toast.LENGTH_LONG).show();
                    mAuth.signOut();
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                setLoading(false);
                mAuth.signOut();
                Toast.makeText(AdminLoginActivity.this, "Database Error.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void navigateToAdminDashboard() {
        Intent intent = new Intent(AdminLoginActivity.this, AdminDashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            loginButton.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            loginButton.setEnabled(true);
        }
    }
}