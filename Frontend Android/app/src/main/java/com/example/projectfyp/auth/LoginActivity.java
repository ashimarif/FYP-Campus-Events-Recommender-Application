package com.example.projectfyp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.projectfyp.MainActivity;
import com.example.projectfyp.R;
// Ensure you have created this Activity or the code will show an error
import com.example.projectfyp.admin.AdminLoginActivity;
import com.example.projectfyp.auth.ChooseInterestActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    // XML Views
    EditText mEmailEditText, mPasswordEditText;
    Button mLoginButton;
    TextView mRegisterTextView, mAdminLoginTextView;
    ProgressBar mProgressBar;

    // Firebase
    FirebaseAuth fAuth;
    DatabaseReference fRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // 1. Initialize Firebase
        fAuth = FirebaseAuth.getInstance();

        // 2. Connect XML views to Java
        mEmailEditText = findViewById(R.id.emailEditText);
        mPasswordEditText = findViewById(R.id.passwordEditText);
        mLoginButton = findViewById(R.id.loginButton);
        mRegisterTextView = findViewById(R.id.registerTextView);
        mAdminLoginTextView = findViewById(R.id.adminLoginTextView);
        mProgressBar = findViewById(R.id.progressBar);

        // 3. Auto-Login Check
        // If user is already logged in, check their data and redirect immediately
        if (fAuth.getCurrentUser() != null) {
            checkUserInterests(fAuth.getCurrentUser().getUid());
        }

        // 4. Login Button Listener (Student Login)
        mLoginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = mEmailEditText.getText().toString().trim();
                String password = mPasswordEditText.getText().toString().trim();

                if (TextUtils.isEmpty(email)) {
                    mEmailEditText.setError("Email is required.");
                    return;
                }
                if (TextUtils.isEmpty(password)) {
                    mPasswordEditText.setError("Password is required.");
                    return;
                }

                mProgressBar.setVisibility(View.VISIBLE);

                // Authenticate with Firebase Auth
                fAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            Toast.makeText(LoginActivity.this, "Logged in Successfully.", Toast.LENGTH_SHORT).show();
                            // Check if the user has set their interests
                            checkUserInterests(fAuth.getCurrentUser().getUid());
                        } else {
                            Toast.makeText(LoginActivity.this, "Error! " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                            mProgressBar.setVisibility(View.GONE);
                        }
                    }
                });
            }
        });

        // 5. Register Link Listener
        mRegisterTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getApplicationContext(), RegisterActivity.class));
            }
        });

        // 6. Admin Login Link Listener
        // Redirects to a separate AdminLoginActivity
        mAdminLoginTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, AdminLoginActivity.class);
                startActivity(intent);
            }
        });
    }

    /**
     * Checks the database to see if the user has an "interests" node.
     * - If YES: Goes to MainActivity
     * - If NO: Goes to ChooseInterestActivity
     */
    private void checkUserInterests(String userId) {
        mProgressBar.setVisibility(View.VISIBLE);

        // Pointing to the 'users' node
        fRef = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(userId);

        fRef.child("interests").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Intent intent;
                // Check if 'interests' exists and has children
                if (snapshot.exists() && snapshot.getChildrenCount() > 0) {
                    // User setup is complete -> Main App
                    intent = new Intent(getApplicationContext(), MainActivity.class);
                } else {
                    // User needs to select interests -> Interest Picker
                    intent = new Intent(getApplicationContext(), ChooseInterestActivity.class);
                }

                mProgressBar.setVisibility(View.GONE);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                mProgressBar.setVisibility(View.GONE);
                Toast.makeText(LoginActivity.this, "Error checking user data: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}