package com.example.projectfyp.model;

import com.google.firebase.database.Exclude;
import java.io.Serializable;

public class Event implements Serializable {

    // This ID is the key in Firebase (e.g., "-N12345...")
    // We @Exclude it because it's the key, not part of the value object
    @Exclude
    public String eventId;

    // --- NEW FIELD: The Admin Signature ---
    // This tracks WHICH admin uploaded this event.
    public String uploadedBy;
    // --------------------------------------

    // --- Transparency Field (For Recommendations) ---
    @Exclude
    private String recommendationReason;

    // --- Standard Event Fields ---
    public String eventName;
    public String eventCategory;
    public String eventDescription;
    public String eventType;
    public String tagsKeyword;
    public String eventDate;
    public String location;
    public String benefits;
    public Object costRM;
    public String organizer;

    // Default Empty Constructor (Required for Firebase)
    public Event() { }

    // --- NEW GETTER & SETTER ---
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    // ---------------------------

    // --- Existing Getters and Setters ---

    @Exclude
    public String getEventId() { return eventId; }
    @Exclude
    public void setEventId(String eventId) { this.eventId = eventId; }

    @Exclude
    public String getRecommendationReason() { return recommendationReason; }
    @Exclude
    public void setRecommendationReason(String reason) { this.recommendationReason = reason; }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }

    public String getEventCategory() { return eventCategory; }
    public void setEventCategory(String eventCategory) { this.eventCategory = eventCategory; }

    public String getEventDescription() { return eventDescription; }
    public void setEventDescription(String eventDescription) { this.eventDescription = eventDescription; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getTagsKeyword() { return tagsKeyword; }
    public void setTagsKeyword(String tagsKeyword) { this.tagsKeyword = tagsKeyword; }

    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getBenefits() { return benefits; }
    public void setBenefits(String benefits) { this.benefits = benefits; }

    // Logic to handle Cost being either String ("Free") or Long (5)
    public String getCostRM() {
        if (costRM instanceof Long) return String.valueOf(costRM);
        else if (costRM instanceof String) return (String) costRM;
        else return "";
    }
    public void setCostRM(Object costRM) { this.costRM = costRM; }

    public String getOrganizer() { return organizer; }
    public void setOrganizer(String organizer) { this.organizer = organizer; }
}