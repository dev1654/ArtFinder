# ArtFinder 🔭

An Android application that allows users to discover artworks and galleries from the Art Institute of Chicago. Users can explore official artwork information, view art locations on a map, and build their personal collection by marking visited artworks and uploading photos.

---

## Features

### 🔐 Authentication
- User registration and login using Firebase Authentication (email/password)
- Persistent login session with splash screen auth check

### 🖼️ Art Gallery
- Browse artworks fetched from the [Art Institute of Chicago Public API](https://api.artic.edu/docs/)
- Infinite scroll pagination
- Search artworks by name
- View detailed artwork information including artist, type, origin, and image

### 📍 Location & Maps
- View artwork location on Google Maps within the detail screen
- Show user's current location on the map
- Distinguished markers — green for visited artworks, orange for unvisited

### ✅ Visited Artworks
- Mark any artwork as visited — saved to Firebase Firestore
- View your personal visited artworks collection with visit date
- Delete artworks from your visited list
- Changes sync in real time to the cloud

### 📸 Photos & Points
- Take a photo or upload from gallery for any visited artwork
- Photos saved to Firebase Storage
- Point rewards system:
  - 1–5 photos = **10 points**
  - 6–10 photos = **20 points** (max per artwork)
- Achievement badges based on total points:
  - 🔭 **Explorer** — 0 to 100 points
  - 🎨 **Curator** — 101 to 250 points
  - 🏛️ **Archivist** — 251 to 500 points

### 👤 Profile
- View your current badge, total points, and progress to next badge
- See stats: artworks visited, photos uploaded, total points
- Badge roadmap showing all achievements

---

## Tech Stack

| Category | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM + Repository |
| Authentication | Firebase Auth |
| Database | Firebase Firestore |
| Storage | Firebase Storage |
| Networking | Retrofit + Gson |
| Image Loading | Coil |
| Maps | Google Maps SDK |
| Location | Google Play Services Location |

---

## Project Structure

```
com.example.artfinder
├── data
│   ├── ArtApiService.kt       # Retrofit API interface
│   ├── ArtModels.kt           # Data models
│   └── RetrofitClient.kt      # Retrofit singleton
├── ui
│   ├── theme                  # Colors, typography, theme
│   ├── SplashActivity.kt      # Splash screen with auth routing
│   ├── LoginActivity.kt       # Login screen
│   ├── RegisterActivity.kt    # Registration screen
│   ├── MainActivity.kt        # Gallery list screen
│   ├── DetailActivity.kt      # Artwork detail + map + photos
│   ├── VisitedActivity.kt     # Visited artworks collection
│   ├── ProfileActivity.kt     # User profile + badges
│   └── BottomNav.kt           # Bottom navigation bar
└── viewmodel
    ├── ArtViewModel.kt        # ViewModel for gallery
    └── ArtRepository.kt       # Repository (API + Firestore + Storage)
```

---

## Setup Instructions

1. Clone the repository
2. Open in Android Studio
3. Create a Firebase project and download `google-services.json` to the `app/` directory
4. Create a `local.properties` file in the root of the project and add your Google Maps API key:
```
MAPS_API_KEY=your_maps_api_key_here
```
5. Build and run on an emulator or physical device (API 24+)

> ⚠️ `google-services.json` and `local.properties` are not included in this repository for security reasons. You must create your own Firebase project and obtain your own API keys.

---

## Security

- `google-services.json` is excluded from version control via `.gitignore`
- Google Maps API key is stored in `local.properties` (excluded from version control) and injected at build time via `build.gradle.kts` using `gradleLocalProperties`
- Maps API key is restricted in Google Cloud Console to this app's package name and SHA-1 fingerprint

---

## API Used

- **Art Institute of Chicago Public API**
- Base URL: `https://api.artic.edu/api/v1/`
- Only public domain artworks are used in compliance with their copyright policy

---

## Course

ITE 5433 – Android App Development 2