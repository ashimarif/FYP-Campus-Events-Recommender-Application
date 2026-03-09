package com.example.projectfyp.admin;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.projectfyp.R;
import com.example.projectfyp.model.Event;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddEditEventActivity extends AppCompatActivity {

    private static final String TAG = "AddEditEventActivity";
    private static final String RTDB_URL = "https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app";

    // Firebase
    private DatabaseReference eventsRef, usersRef, adminsRef; // Added adminsRef
    private FirebaseAuth mAuth;

    // State
    private Event currentEvent = null;
    private boolean isEditMode = false;

    // UI Elements
    private TextInputEditText eventNameEditText, descriptionEditText, dateEditText,
            costEditText, locationEditText, tagsEditText, organizerEditText;

    private AutoCompleteTextView categoryAutoComplete, typeAutoComplete;
    private ChipGroup benefitsChipGroup;

    private MaterialButton saveEventButton, deleteEventButton;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_event);

        // 1. Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        eventsRef = FirebaseDatabase.getInstance(RTDB_URL).getReference("events");
        usersRef = FirebaseDatabase.getInstance(RTDB_URL).getReference("users");
        // [NEW] Add Reference to 'admins' node
        adminsRef = FirebaseDatabase.getInstance(RTDB_URL).getReference("admins");

        // 2. Setup UI
        setupToolbar();
        initViews();
        setupDropdowns();
        setupDatePicking();

        // 3. Logic Check (Edit vs New)
        checkIntentForEditMode();

        // 4. Handle Organizer Name Logic
        if (!isEditMode) {
            // CASE 1: Creating a NEW event -> Fetch my Admin username
            fetchAdminName();
        } else {
            // CASE 2: Editing -> Keep existing, unless it's broken
            String currentOrganizer = organizerEditText.getText().toString();
            if (currentOrganizer.equals("Admin") || currentOrganizer.isEmpty()) {
                fetchAdminName();
            }
        }

        // 5. Button Listeners
        saveEventButton.setOnClickListener(v -> saveEvent());
        deleteEventButton.setOnClickListener(v -> deleteEvent());
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void initViews() {
        eventNameEditText = findViewById(R.id.eventNameEditText);
        descriptionEditText = findViewById(R.id.descriptionEditText);
        dateEditText = findViewById(R.id.dateEditText);
        costEditText = findViewById(R.id.costEditText);
        locationEditText = findViewById(R.id.locationEditText);
        tagsEditText = findViewById(R.id.tagsEditText);
        organizerEditText = findViewById(R.id.organizerEditText);

        categoryAutoComplete = findViewById(R.id.categoryAutoComplete);
        typeAutoComplete = findViewById(R.id.typeAutoComplete);
        benefitsChipGroup = findViewById(R.id.benefitsChipGroup);

        saveEventButton = findViewById(R.id.saveEventButton);
        deleteEventButton = findViewById(R.id.deleteEventButton);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupDropdowns() {
        String[] categories = {"Academic", "Sports", "Arts & Culture", "Leadership", "Spiritual", "Social / Leisure", "Technology", "Agriculture"};
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
        categoryAutoComplete.setAdapter(catAdapter);

        String[] types = {"Workshop", "Seminar", "Competition", "Festival", "Talk", "Volunteer Program"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, types);
        typeAutoComplete.setAdapter(typeAdapter);
    }

    // --- [FIXED] Fetch Name from 'admins' node ---
    private void fetchAdminName() {
        if (mAuth.getCurrentUser() == null) return;

        String uid = mAuth.getCurrentUser().getUid();

        // CHANGE: Use adminsRef instead of usersRef
        adminsRef.child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Get 'username' from the Admin node (e.g. "FSKM")
                    String name = snapshot.child("username").getValue(String.class);

                    if (name != null && !name.isEmpty()) {
                        organizerEditText.setText(name);
                    } else {
                        organizerEditText.setText("Admin");
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Ignore
            }
        });
    }

    private void setupDatePicking() {
        final Calendar calendar = Calendar.getInstance();
        DatePickerDialog.OnDateSetListener dateSetListener = (view, year, monthOfYear, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, monthOfYear);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            String dateFormat = "dd/MM/yyyy";
            SimpleDateFormat sdf = new SimpleDateFormat(dateFormat, Locale.getDefault());
            dateEditText.setText(sdf.format(calendar.getTime()));
        };

        dateEditText.setOnClickListener(v -> {
            new DatePickerDialog(AddEditEventActivity.this, dateSetListener,
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
        });
    }

    private void checkIntentForEditMode() {
        Intent intent = getIntent();
        if (intent.hasExtra("EXTRA_EVENT_OBJECT")) {
            currentEvent = (Event) intent.getSerializableExtra("EXTRA_EVENT_OBJECT");
        }

        if (currentEvent != null && currentEvent.getEventId() != null) {
            isEditMode = true;

            eventNameEditText.setText(currentEvent.getEventName());
            descriptionEditText.setText(currentEvent.getEventDescription());
            dateEditText.setText(currentEvent.getEventDate());
            locationEditText.setText(currentEvent.getLocation());
            tagsEditText.setText(currentEvent.getTagsKeyword());
            costEditText.setText(currentEvent.getCostRM());
            organizerEditText.setText(currentEvent.getOrganizer());

            categoryAutoComplete.setText(currentEvent.getEventCategory(), false);
            typeAutoComplete.setText(currentEvent.getEventType(), false);

            setBenefitsChips(currentEvent.getBenefits());

            saveEventButton.setText("Update Event");
            deleteEventButton.setVisibility(View.VISIBLE);
        } else {
            isEditMode = false;
            saveEventButton.setText("Save Event");
            deleteEventButton.setVisibility(View.GONE);
        }
    }

    private void setBenefitsChips(String benefitsString) {
        if (benefitsString == null) return;
        for (int i = 0; i < benefitsChipGroup.getChildCount(); i++) {
            View child = benefitsChipGroup.getChildAt(i);
            if (child instanceof Chip) {
                Chip chip = (Chip) child;
                if (benefitsString.contains(chip.getText().toString())) {
                    chip.setChecked(true);
                }
            }
        }
    }

    private void saveEvent() {
        if (!validateForm()) return;

        progressBar.setVisibility(View.VISIBLE);

        Event eventToSave = (isEditMode && currentEvent != null) ? currentEvent : new Event();

        eventToSave.setEventName(eventNameEditText.getText().toString().trim());
        eventToSave.setEventDescription(descriptionEditText.getText().toString().trim());
        eventToSave.setEventDate(dateEditText.getText().toString().trim());
        eventToSave.setLocation(locationEditText.getText().toString().trim());
        eventToSave.setTagsKeyword(tagsEditText.getText().toString().trim());

        // This will save whatever is currently in the box (e.g. "FSKM")
        eventToSave.setOrganizer(organizerEditText.getText().toString().trim());

        eventToSave.setEventCategory(categoryAutoComplete.getText().toString());
        eventToSave.setEventType(typeAutoComplete.getText().toString());

        String costInput = costEditText.getText().toString().trim();
        eventToSave.setCostRM(costInput.isEmpty() ? "Free" : costInput);

        List<String> selectedBenefits = new ArrayList<>();
        for (int id : benefitsChipGroup.getCheckedChipIds()) {
            Chip chip = findViewById(id);
            if (chip != null) {
                selectedBenefits.add(chip.getText().toString());
            }
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            eventToSave.setBenefits(String.join(", ", selectedBenefits));
        } else {
            StringBuilder sb = new StringBuilder();
            for(String s : selectedBenefits) sb.append(s).append(", ");
            if(sb.length() > 0) sb.setLength(sb.length() - 2);
            eventToSave.setBenefits(sb.toString());
        }

        if (!isEditMode && mAuth.getCurrentUser() != null) {
            eventToSave.setUploadedBy(mAuth.getCurrentUser().getUid());
        }

        String eventId = isEditMode ? currentEvent.getEventId() : eventsRef.push().getKey();
        eventToSave.setEventId(eventId);

        eventsRef.child(eventId).setValue(eventToSave)
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Event " + (isEditMode ? "Updated" : "Created") + "!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Log.e(TAG, "Failed to save event.", task.getException());
                        Toast.makeText(this, "Error saving event.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void deleteEvent() {
        if (currentEvent == null || currentEvent.getEventId() == null) return;
        progressBar.setVisibility(View.VISIBLE);
        eventsRef.child(currentEvent.getEventId()).removeValue()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Event Deleted.", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Error deleting event.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean validateForm() {
        if (eventNameEditText.getText().toString().trim().isEmpty()) {
            eventNameEditText.setError("Required");
            return false;
        }
        if (dateEditText.getText().toString().trim().isEmpty()) {
            dateEditText.setError("Required");
            return false;
        }
        if (locationEditText.getText().toString().trim().isEmpty()) {
            locationEditText.setError("Required");
            return false;
        }
        return true;
    }
}