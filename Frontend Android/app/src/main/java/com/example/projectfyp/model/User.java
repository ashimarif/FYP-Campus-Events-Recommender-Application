package com.example.projectfyp.model;

public class User {
    // These variable names MUST match the keys in your database
    public String username;
    public String email;
    public String studentId;

    // A default, empty constructor is REQUIRED for Firebase
    public User() {
    }

    // A constructor to make creating a new user easier
    public User(String username, String email, String studentId) {
        this.username = username;
        this.email = email;
        this.studentId = studentId;
    }

    // --- Getters and Setters ---
    // These are also required by Firebase to read data
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }


}