package com.example.projectfyp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.projectfyp.PastEventCheckActivity;
import com.example.projectfyp.R;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

public class ChooseInterestActivity extends AppCompatActivity {

    private static final String TAG = "ChooseInterestActivity";

    // UI Elements
    ChipGroup cgFaculty, cgFormats, cgGoals, cgTopics;
    Button nextButton;
    ProgressBar progressBar;

    // Firebase
    DatabaseReference userInterestsRef;
    FirebaseAuth fAuth;
    String userID;

    // --- WEIGHTING CONSTANTS ---
    final int FACULTY_WEIGHT = 5;
    final int GOAL_WEIGHT = 4;
    final int FORMAT_WEIGHT = 3;
    final int TOPIC_WEIGHT = 1;

    // List to hold keywords for the next screen
    ArrayList<String> searchKeywords;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_choose_interest);

        fAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = fAuth.getCurrentUser();

        if (currentUser == null) {
            Log.e(TAG, "User is not logged in. Redirecting to LoginActivity.");
            goToLogin();
            return;
        }
        userID = currentUser.getUid();

        userInterestsRef = FirebaseDatabase.getInstance("https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("users").child(userID).child("interests");

        // Connect XML views
        cgFaculty = findViewById(R.id.cgFaculty);
        cgFormats = findViewById(R.id.cgFormats);
        cgGoals = findViewById(R.id.cgGoals);
        cgTopics = findViewById(R.id.cgTopics);

        nextButton = findViewById(R.id.nextButton);
        progressBar = findViewById(R.id.progressBar);

        searchKeywords = new ArrayList<>();

        // Change button text if editing
        if (getIntent().getBooleanExtra("IS_EDIT_MODE", false)) {
            nextButton.setText("Save Changes");
        }

        nextButton.setOnClickListener(v -> saveInterests());
    }

    private void saveInterests() {
        progressBar.setVisibility(View.VISIBLE);
        nextButton.setEnabled(false);

        List<String> weightedInterests = new ArrayList<>();
        searchKeywords.clear();

        // --- 1. Faculty ---
        int selectedFacultyId = cgFaculty.getCheckedChipId();
        if (selectedFacultyId == R.id.chip_fskm) {
            String keywords = "FSKM Computer Science Technology Tech IT";
            addWeightedInterest(weightedInterests, keywords, FACULTY_WEIGHT);
            addSearchKeyword(keywords);
        } else if (selectedFacultyId == R.id.chip_fpa) {
            String keywords = "FPA Agrotechnology Agriculture Plantation Farming";
            addWeightedInterest(weightedInterests, keywords, FACULTY_WEIGHT);
            addSearchKeyword(keywords);
        }

        // --- 2. Formats ---
        addInterestsFromChipGroup(weightedInterests, cgFormats, FORMAT_WEIGHT);

        // --- 3. Goals ---
        addInterestsFromChipGroup(weightedInterests, cgGoals, GOAL_WEIGHT);

        // --- 4. Topics ---
        addInterestsFromChipGroup(weightedInterests, cgTopics, TOPIC_WEIGHT);

        // --- Validation ---
        if (weightedInterests.isEmpty()) {
            Toast.makeText(this, "Please select at least one interest.", Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            nextButton.setEnabled(true);
            return;
        }

        // --- Save to Firebase ---
        userInterestsRef.setValue(weightedInterests)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);

                    // --- LOGIC CHANGE HERE ---
                    boolean isEditMode = getIntent().getBooleanExtra("IS_EDIT_MODE", false);

                    if (isEditMode) {
                        // CASE A: Coming from Profile -> Just finish and go back
                        Toast.makeText(ChooseInterestActivity.this, "Profile Updated!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        // CASE B: Signing Up -> Continue to Past Events
                        Toast.makeText(ChooseInterestActivity.this, "Preferences saved!", Toast.LENGTH_SHORT).show();
                        goToPastEventCheck();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    nextButton.setEnabled(true);
                    Toast.makeText(ChooseInterestActivity.this, "Error! " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void addInterestsFromChipGroup(List<String> list, ChipGroup chipGroup, int weight) {
        for (int id : chipGroup.getCheckedChipIds()) {
            String interestText = getInterestKeyFromId(id);
            if (!interestText.isEmpty()) {
                addWeightedInterest(list, interestText, weight);
                addSearchKeyword(interestText);
            }
        }
    }

    private void addSearchKeyword(String fullKeywords) {
        if (fullKeywords != null && !fullKeywords.isEmpty()) {
            searchKeywords.add(fullKeywords);
        }
    }

    private String getInterestKeyFromId(int id) {
        if (id == R.id.format_workshop) return "Workshop Training Hands-on Bengkel Technical";
        if (id == R.id.format_seminar) return "Seminar Talk Forum Ceramah Speaker Knowledge";
        if (id == R.id.format_competition) return "Competition Challenge Hackathon Pertandingan Tournament Game";
        if (id == R.id.format_social) return "Social Cultural Festival Entertainment Carnival Santai Fun";

        if (id == R.id.goal_technical) return "Technical Skills Coding Hard-skills Programming Engineering";
        if (id == R.id.goal_agri_science) return "Agricultural Agrotechnology Plant Science Farming Ladang Soil Nature";
        if (id == R.id.goal_soft_skills) return "Soft Skills Leadership Communication Kepimpinan Teamwork";
        if (id == R.id.goal_networking) return "Networking Career Development Industry Alumni Job";
        if (id == R.id.goal_spiritual) return "Spirituality Knowledge Islam Rohani Agama Islamic Quran";
        if (id == R.id.goal_social) return "Social Bonding Friends Recreation Leisure";

        if (id == R.id.topic_programming) return "Programming Coding Development Java Python Web App";
        if (id == R.id.topic_cybersecurity) return "Cybersecurity Hacking Network Security Linux";
        if (id == R.id.topic_plantation) return "Plantation Crop Management Soil Pest Fertilizer";
        if (id == R.id.topic_livestock) return "Livestock Animal Science Veterinary Ternakan";
        if (id == R.id.topic_sports) return "Sports Sukan Badminton Futsal Fitness Run Jogging";
        if (id == R.id.topic_music) return "Music Busking Concert Acoustic Band Performance";
        if (id == R.id.topic_entrepreneurship) return "Entrepreneurship Business Bisnes Startup Marketing Finance";
        if (id == R.id.topic_volunteering) return "Volunteering Charity SULAM Community Khidmat Masyarakat";

        return "";
    }

    private void addWeightedInterest(List<String> list, String interest, int weight) {
        for (int i = 0; i < weight; i++) {
            list.add(interest);
        }
    }

    private void goToPastEventCheck() {
        Intent intent = new Intent(getApplicationContext(), PastEventCheckActivity.class);
        intent.putStringArrayListExtra("USER_INTERESTS", searchKeywords);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void goToLogin() {
        Intent intent = new Intent(getApplicationContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}