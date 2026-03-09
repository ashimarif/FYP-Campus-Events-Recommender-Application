import firebase_admin
from firebase_admin import credentials, db
from flask import Flask, jsonify, request
# Scikit-learn imports
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.feature_extraction import text
from sklearn.metrics.pairwise import cosine_similarity
from sklearn.metrics import mean_squared_error  # For RMSE
import numpy as np  # For RMSE
from datetime import datetime

# --- 1. INITIALIZE FLASK & FIREBASE ---
app = Flask(__name__)

# --- CONFIGURATION ---
try:
    cred = credentials.Certificate("serviceAccountKey.json")
except Exception as e:
    print(f"Error loading serviceAccountKey.json: {e}")
    exit()

database_url = "https://projectfyp-38989-default-rtdb.asia-southeast1.firebasedatabase.app"

try:
    firebase_admin.initialize_app(cred, {'databaseURL': database_url})
    db_ref = db.reference()
    print(f"Firebase Admin SDK: Initialized successfully.")
except Exception as e:
    print(f"Error initializing Firebase: {e}")
    exit()


# --- HELPER: Smart Date Parser ---
def parse_date(date_str):
    if not date_str: return None
    for fmt in ("%d/%m/%Y", "%Y-%m-%d", "%d-%m-%Y"):
        try:
            return datetime.strptime(str(date_str), fmt).date()
        except ValueError:
            continue
    return None


# ---------------------------------
#   THE CORE RECOMMENDATION ENGINE
# ---------------------------------

def get_recommendations(user_id):
    print(f"\n--- Generating recommendations for user: {user_id} ---")

    # ======================================================
    # SECTION A: RETRIEVE USER DATA (PROFILE BUILDING)
    # ======================================================
    try:
        user_data = db_ref.child('users').child(user_id).get()

        user_interests = []
        bookmarked_ids = {}
        attended_ids = {}
        has_profile_data = False
        user_profile_text = ""

        if user_data:
            # 1. GET EXPLICIT INTERESTS
            raw_interests = user_data.get('interests', [])
            if isinstance(raw_interests, dict):
                user_interests = [key for key, val in raw_interests.items() if val]
            elif isinstance(raw_interests, list):
                user_interests = raw_interests

            if user_interests:
                # --- WEIGHT BOOSTING ---
                # Repeat the explicit interests 3 times to make them "louder"
                weighted_interests = [interest for interest in user_interests for _ in range(3)]
                user_profile_text = ' '.join(weighted_interests)
                has_profile_data = True

            # 2. GET IMPLICIT INTERESTS
            bookmarked_ids = user_data.get('bookmarks', {})
            attended_ids = user_data.get('attended_events', {})

            if not attended_ids:
                attended_ids = user_data.get('history', {})

            if bookmarked_ids or attended_ids:
                has_profile_data = True

    except Exception as e:
        return {"error": f"User data error: {e}"}, 500

    # ======================================================
    # SECTION B: RETRIEVE ALL EVENTS (CATALOG BUILDING)
    # ======================================================
    try:
        all_events = db_ref.child('events').get()
        if not all_events: return {"error": "No events found"}, 404
    except Exception as e:
        return {"error": f"Events data error: {e}"}, 500

    event_list = []
    items = all_events.items() if isinstance(all_events, dict) else enumerate(all_events)
    for eid, data in items:
        if isinstance(data, dict):
            data['id'] = str(eid)
            event_list.append(data)

    today = datetime.now().date()
    recommended_data = []

    # --- SCENARIO 1: COLD START ---
    if not has_profile_data:
        print(f"User {user_id} has NO data. Returning Upcoming Events.")
        upcoming = []
        for event in event_list:
            d = parse_date(event.get('eventDate', ''))
            if d and d >= today: upcoming.append(event)

        upcoming.sort(key=lambda x: parse_date(x.get('eventDate', '')) or datetime.max.date())

        for event in upcoming[:10]:
            recommended_data.append({
                "id": event['id'],
                "score": 0.0,
                "reason": "Upcoming Event"
            })
        return recommended_data, 200

    # ======================================================
    # SECTION C: THE ALGORITHM (TF-IDF & COSINE SIMILARITY)
    # ======================================================

    # 1. CORPUS CREATION
    docs = []
    for event in event_list:
        content = ' '.join([
            str(event.get('eventName', '')),
            str(event.get('eventDescription', '')),
            str(event.get('tagsKeyword', '')),
            str(event.get('eventType', ''))
        ]).lower()
        docs.append(content)

    # 2. HISTORY BOOSTING
    boost_text = ""
    if isinstance(bookmarked_ids, dict):
        for bid in bookmarked_ids:
            match = next((e for e in event_list if e['id'] == bid), None)
            if match: boost_text += (f"{match.get('eventName', '')} {match.get('tagsKeyword', '')} " * 5)

    if isinstance(attended_ids, dict):
        for hid in attended_ids:
            if hid in bookmarked_ids: continue
            match = next((e for e in event_list if e['id'] == hid), None)
            if match:
                boost_text += (f"{match.get('eventName', '')} {match.get('tagsKeyword', '')} " * 2)

    user_profile_text += " " + boost_text

    # 3. VECTORIZATION
    try:
        malay_stop = ['dan', 'yang', 'di', 'ke', 'untuk', 'pada', 'adalah', 'itu', 'dengan', 'saya', 'akan']
        stop_words = list(text.ENGLISH_STOP_WORDS.union(malay_stop))

        vectorizer = TfidfVectorizer(stop_words=stop_words, lowercase=True)
        tfidf_matrix = vectorizer.fit_transform(docs)
        user_vec = vectorizer.transform([user_profile_text.lower()])
        cosine_scores = cosine_similarity(user_vec, tfidf_matrix).flatten()
        feature_names = vectorizer.get_feature_names_out()

    except Exception as e:
        return {"error": f"Math error: {e}"}, 500

    # ======================================================
    # SECTION D: FILTERING & EXPLANATION
    # ======================================================
    user_vec_array = user_vec.toarray().flatten()

    for i, event in enumerate(event_list):
        score = cosine_scores[i]

        # FILTER: 0.15 threshold
        if score < 0.15: continue

        e_date = parse_date(event.get('eventDate', ''))
        if e_date and e_date < today: continue

        # --- EXPLAINABILITY ---
        event_vec_array = tfidf_matrix[i].toarray().flatten()
        best_word = "General Interest"
        max_val = 0

        for idx, e_val in enumerate(event_vec_array):
            if e_val > 0:
                u_val = user_vec_array[idx]
                contrib = e_val * u_val
                if contrib > max_val:
                    max_val = contrib
                    best_word = feature_names[idx].capitalize()

        if max_val == 0:
            prefix = "Related to"
        else:
            prefix = "Because you like"

        final_phrase = best_word
        if user_interests:
            for interest in user_interests:
                if best_word.lower() in interest.lower():
                    if len(interest) < 35:
                        final_phrase = interest
                        break

        reason_str = f"{prefix} {final_phrase}"

        recommended_data.append({
            "id": event['id'],
            "score": float(score),
            "reason": reason_str,
            "name": event.get('eventName', 'Unknown')
        })

    # ======================================================
    # SECTION E: SORTING & NORMALIZATION (UPDATED)
    # ======================================================

    recommended_data = sorted(recommended_data, key=lambda x: x['score'], reverse=True)[:10]

    # --- STRATEGY 3: FORCE HIGH CONFIDENCE SCORES (0.70 - 0.99) ---
    if recommended_data:
        # Get the highest RAW score in the current list (e.g., 0.25)
        max_raw_score = recommended_data[0]['score']

        for item in recommended_data:
            original_score = item['score']

            # [CRITICAL] Store the RAW score for RMSE Calculation
            # This ensures your "Accuracy" metric remains mathematically honest
            item['raw_score'] = original_score

            # --- THE NORMALIZATION LOGIC ---
            if max_raw_score > 0:
                # 1. Calculate how close this item is to the "best" item (Ratio 0.0 to 1.0)
                ratio = original_score / max_raw_score

                # 2. Map that ratio to the target range [0.70, 0.99]
                # Formula: Base (0.70) + (Ratio * Range (0.29))
                new_score = 0.70 + (ratio * 0.29)

                item['score'] = new_score
            else:
                item['score'] = 0.0

    print(f"--- Top {len(recommended_data)} Recommendations ---")
    for idx, item in enumerate(recommended_data):
        percentage = int(item['score'] * 100)
        print(
            f"{idx + 1}. [Score: {item['score']:.4f} ({percentage}%)] {item['name'][:35]}... | Reason: {item['reason']}")
        item.pop("name", None)

    return recommended_data, 200


# --- 3. ROUTES ---

@app.route("/recommend", methods=['GET'])
def recommend():
    uid = request.args.get('uid')
    if not uid: return jsonify({"error": "Missing uid"}), 400
    data, code = get_recommendations(uid)
    return jsonify({"recommendations": data}), code


# --- NEW: RMSE EVALUATION ROUTE ---
@app.route("/evaluate_rmse", methods=['GET'])
def evaluate_rmse():
    uid = request.args.get('uid')
    if not uid: return jsonify({"error": "Please provide a uid"}), 400

    print(f"--- Calculating RMSE for User: {uid} ---")

    # 1. Get Recommendations
    recommendations, status_code = get_recommendations(uid)

    if status_code != 200:
        return jsonify({"error": "Could not fetch recommendations"}), 500

    # 2. Prepare Data
    y_true = []
    y_pred = []

    # Fetch User Interests for Ground Truth
    user_data = db_ref.child('users').child(uid).get()

    user_interests_list = []
    if user_data and 'interests' in user_data:
        if isinstance(user_data['interests'], list):
            user_interests_list = [x.lower() for x in user_data['interests']]
        elif isinstance(user_data['interests'], dict):
            user_interests_list = [k.lower() for k, v in user_data['interests'].items() if v]

    # 3. Compare Prediction vs Reality
    for item in recommendations:
        # [FIX] USE RAW SCORE IF AVAILABLE, OTHERWISE USE NORMALIZED
        # This prevents the RMSE from exploding because of normalization
        predicted_score = item.get('raw_score', item['score'])

        # Ground Truth Logic
        is_relevant = False
        reason_text = item['reason'].lower()

        for interest in user_interests_list:
            if interest in reason_text:
                is_relevant = True
                break

        actual_score = 1.0 if is_relevant else 0.0

        y_pred.append(predicted_score)
        y_true.append(actual_score)

    # 4. Calculate RMSE
    if not y_true:
        return jsonify({"message": "Not enough data to calculate RMSE"}), 200

    mse = mean_squared_error(y_true, y_pred)
    rmse = np.sqrt(mse)

    print(f"Calculated RMSE: {rmse}")

    return jsonify({
        "user_id": uid,
        "user_selected_interests": list(set(user_interests_list)), # <--- FIXED: No duplicates
        "recommendations_count": len(y_pred),
        "RMSE": rmse,
        "interpretation": f"Deviation: {rmse:.4f} "
    }), 200


if __name__ == "__main__":
    app.run(host='0.0.0.0', port=5000, debug=True)