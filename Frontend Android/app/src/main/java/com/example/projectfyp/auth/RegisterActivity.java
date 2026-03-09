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

import com.example.projectfyp.R;
import com.example.projectfyp.model.User;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class RegisterActivity extends AppCompatActivity {

    // XML Views
    // Added mConfirmPasswordEditText
    EditText mUsernameEditText, mEmailEditText, mStudentIdEditText, mPasswordEditText, mConfirmPasswordEditText;
    Button mSignUpButton;
    TextView mLoginLinkTextView;
    ProgressBar mProgressBar;

    // Firebase
    FirebaseAuth fAuth;
    FirebaseDatabase fDatabase;
    DatabaseReference fRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // 1. Initialize Firebase
        fAuth = FirebaseAuth.getInstance();
        fDatabase = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app");

        // 2. Bind Java Variables
        mUsernameEditText = findViewById(R.id.usernameEditText);
        mEmailEditText = findViewById(R.id.emailEditText);
        mStudentIdEditText = findViewById(R.id.studentIdEditText);
        mPasswordEditText = findViewById(R.id.passwordEditText);
        mConfirmPasswordEditText = findViewById(R.id.confirmPasswordEditText); // NEW
        mSignUpButton = findViewById(R.id.signUpButton);
        mLoginLinkTextView = findViewById(R.id.loginLinkTextView);
        mProgressBar = findViewById(R.id.progressBar);

        // 3. Sign Up Button Logic
        mSignUpButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = mEmailEditText.getText().toString().trim();
                String password = mPasswordEditText.getText().toString().trim();
                String confirmPassword = mConfirmPasswordEditText.getText().toString().trim(); // NEW
                String username = mUsernameEditText.getText().toString().trim();
                String studentId = mStudentIdEditText.getText().toString().trim();

                // --- Input Validation ---
                if (TextUtils.isEmpty(username)) {
                    mUsernameEditText.setError("Username is required.");
                    return;
                }
                if (TextUtils.isEmpty(email)) {
                    mEmailEditText.setError("Email is required.");
                    return;
                }

                if (TextUtils.isEmpty(studentId)) {
                    mStudentIdEditText.setError("Student ID is required.");
                    return;
                }
                if (studentId.length() != 10) {
                    mStudentIdEditText.setError("Student ID must be 10 numbers");
                    return;
                }

                if (TextUtils.isEmpty(password)) {
                    mPasswordEditText.setError("Password is required.");
                    return;
                }
                if (password.length() < 6) {
                    mPasswordEditText.setError("Password must be >= 6 characters.");
                    return;
                }

                // --- NEW: CONFIRM PASSWORD CHECK ---
                if (!password.equals(confirmPassword)) {
                    mConfirmPasswordEditText.setError("Passwords do not match.");
                    return;
                }

                // Show Loading
                mProgressBar.setVisibility(View.VISIBLE);

                // Create User in Firebase Auth
                fAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            String userID = fAuth.getCurrentUser().getUid();

                            fRef = fDatabase.getReference("users");
                            User user = new User(username, email, studentId);

                            fRef.child(userID).setValue(user).addOnCompleteListener(new OnCompleteListener<Void>() {
                                @Override
                                public void onComplete(@NonNull Task<Void> task) {
                                    mProgressBar.setVisibility(View.GONE);
                                    if (task.isSuccessful()) {
                                        Toast.makeText(RegisterActivity.this, "Registration complete. Please log in.", Toast.LENGTH_LONG).show();
                                        fAuth.signOut();
                                        Intent intent = new Intent(getApplicationContext(), LoginActivity.class);
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                        startActivity(intent);
                                        finish();
                                    } else {
                                        Toast.makeText(RegisterActivity.this, "Error saving user data! " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                            });

                        } else {
                            Toast.makeText(RegisterActivity.this, "Error! " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                            mProgressBar.setVisibility(View.GONE);
                        }
                    }
                });
            }
        });

        // 4. "Already Registered?" Link Logic
        mLoginLinkTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getApplicationContext(), LoginActivity.class));
                finish();
            }
        });
    }
}