<div align="center">

# QADAM EVENTS

**Discover · Host · Experience Campus & Tech Events**

Kotlin · Jetpack Compose · Material 3 · Koin · Firebase · SceneView 3D · Media3 ExoPlayer

</div>

---

**Qadam Events** is an Android application built for discovering local hackathons, workshops, and community meetups, publishing your own events, and exploring event moments through short vertical reels.

---

## App Flow (Step-by-Step)

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/login_page_1.png" width="160" alt="01 · Sign In"/><br/>
      <sub><b>01 · Sign In</b><br/>Kinetic 3D header & auth</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/register_page_2.png" width="160" alt="02 · Create Account"/><br/>
      <sub><b>02 · Register</b><br/>Quick social & email entry</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/profile_page_3.png" width="160" alt="03 · Profile"/><br/>
      <sub><b>03 · Profile</b><br/>Adaptive cover & saved tabs</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/create_event_page_4.png" width="160" alt="04 · Create Event"/><br/>
      <sub><b>04 · Create Event</b><br/>Cover, schedule & venue</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/after_creating_event_5.png" width="160" alt="05 · Published Event"/><br/>
      <sub><b>05 · Published Card</b><br/>Live Firestore sync</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/show_details_event_6.png" width="160" alt="06 · Event Details"/><br/>
      <sub><b>06 · Event Details</b><br/>Highlights, Maps & Join CTA</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/reels_page_7.png" width="160" alt="07 · Reels"/><br/>
      <sub><b>07 · Reels</b><br/>VerticalPager & ExoPlayer</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/explore_page_8.png" width="160" alt="08 · Explore"/><br/>
      <sub><b>08 · Explore Feed</b><br/>Sticky dates & hero cards</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/explore_page_header_9.png" width="160" alt="09 · Explore Header"/><br/>
      <sub><b>09 · Search & Location</b><br/>GPS city & inline search</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/settings_page_10.png" width="160" alt="10 · Settings"/><br/>
      <sub><b>10 · Settings</b><br/>Account & sign-out sheet</sub>
    </td>
  </tr>
</table>

---

## Architecture

The codebase follows **Clean Architecture + MVVM** with reactive `StateFlow` pipelines and **Koin** dependency injection (`di/AppModule.kt`, `di/FirebaseModule.kt`, `di/NetworkModule.kt`):

```mermaid
flowchart LR
    UI["Compose UI<br/>(ui/*)"] -->|Events & Intents| VM["ViewModels<br/>(StateFlow / SavedStateHandle)"]
    VM --> UC["Domain UseCases & Models<br/>(domain/*)"]
    UC --> REPO["Repositories<br/>(Auth, Events, Location, Interactions)"]
    REPO --> FB["Firebase<br/>(Auth · Firestore · FCM · Analytics)"]
    REPO --> NET["Retrofit + OkHttp<br/>(PostApi)"]
    REPO --> LOC["FusedLocation + Geocoder<br/>(DeviceLocationRepository)"]
```

<details>
<summary><b>Package Breakdown</b></summary>

| Layer | Package | Responsibility |
| :--- | :--- | :--- |
| **UI** | `ui/auth`, `ui/explore`, `ui/events`, `ui/profile`, `ui/reels`, `ui/navigation` | Stateless Jetpack Compose screens, 3D `.glb` SceneView headers, ExoPlayer reels, Material 3 theme |
| **Domain** | `domain/model`, `domain/repository`, `domain/usecase` | Core entities (`Event`, `AuthUser`), repository contracts, use cases |
| **Data** | `data/repository`, `data/remote`, `data/mapper`, `data/location`, `data/analytics` | Firestore real-time streams, Firebase Auth, Retrofit API, GPS + Geocoder, `safeCall` wrapper |
| **DI & Push** | `di/`, `notifications/` | Koin modules & `QadamMessagingService` (FCM channels & token sync) |

</details>

---

## Tech Stack

- **UI & Media:** Jetpack Compose (BOM `2026.02.01`), Material 3, SceneView `4.79.0` (Filament `.glb` 3D headers), Coil `2.7.0`, Media3 ExoPlayer `1.9.0`
- **Architecture & DI:** MVVM, Coroutines & Flow `1.11.0`, Koin `4.1.1`
- **Backend & Device:** Firebase Auth, Cloud Firestore, FCM, Analytics, Retrofit `3.0.0` + OkHttp `4.12.1`, Google Play Services Location

---

## Quick Start

> Add your own `app/google-services.json` from Firebase Console before building.

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests (40 tests)
./gradlew testDebugUnitTest
```
