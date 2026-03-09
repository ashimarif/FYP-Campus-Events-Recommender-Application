# Personalized Campus Events Recommendation Application 🎓

A mobile application designed to solve information overload by recommending campus events to university students based on their specific interests. This system utilizes a **Content-Based Filtering** algorithm to match student profiles with event attributes.

This project was developed as a Final Year Project for Universiti Teknologi MARA (UiTM) Kampus Jasin.

## 🚀 Features

### For Students
* **Personalized Onboarding**: Select academic and extracurricular interests during registration.
* **Smart Dashboard**: Receive highly relevant event recommendations generated via TF-IDF and Cosine Similarity.
* **Event Details & Bookmarking**: View full event logistics, entry fees, and benefits, and save events for later.
* **Search Functionality**: Manually search the event corpus by keyword.
* **Cold-Start Handling**: New users without history are shown upcoming events automatically.

### For Event Administrators
* **Secure Portal**: Dedicated login for event organizers and faculty admins.
* **Event Management (CRUD)**: Add, edit, and delete campus events.
* **Tagging System**: Assign categories, types, and specific keywords to optimize the recommendation engine.

## 🛠️ Technology Stack

This project utilizes a 3-tier architecture:
* **Frontend**: Android (Java, XML) developed in Android Studio.
* **Backend API**: Python (Flask) hosted locally/server.
* **Machine Learning**: `scikit-learn` (TF-IDF Vectorizer, Cosine Similarity, RMSE evaluation).
* **Database & Auth**: Firebase Realtime Database & Firebase Authentication.

## 📂 Repository Structure

This is a monorepo containing both the mobile frontend and the recommendation backend.

```text
├── Frontend_Android/       # Native Android Studio project
│   ├── app/src/main/       # Java source code and XML layouts
│   └── build.gradle        # Android dependencies
├── Backend_Flask/          # Python recommendation server
│   ├── app.py              # Main Flask API and TF-IDF logic
│   ├── requirements.txt    # Python dependencies
│   └── serviceAccountKey.json # (Ignored) Firebase admin credentials
└── README.md
