# Walk2Lose 🚶‍♂️🔥

**Adım At. Keşfet. Yarış.** — A native Android walking & fitness companion built with **Jetpack Compose**, **OpenStreetMap 3D Vector Maps (MapLibre)**, and **Firebase**.

Walk2Lose turns daily step goals into smart, walkable street routes—complete with 3D building visualization, foreground GPS tracking, off-route rerouting, a social community feed, real-time chat, and simultaneous head-to-head live walking duels.

---

## ✨ Key Features

### 🗺️ Smart Route Generation & 3D Navigation
- **Step-Based Challenges:** Pick quick presets (`3,000` / `6,000` / `10,000` steps) or set a custom target with personalized stride length and calorie estimates derived from your height, weight, and age.
- **Round-Trip Loop & One-Way Discovery:** Choose a closed loop that returns via a different street or a one-way route to a new destination.
- **OpenStreetMap 3D Vector Maps:** Powered by **MapLibre** & **OpenFreeMap** with 3D buildings, smooth camera animations, and Light/Dark 3D map styles.
- **Walkable Street Snapping & Rerouting:** Uses **OSRM** & **Overpass API** so waypoints snap onto real walkable streets (never inside buildings), with one-tap route regeneration, off-route rerouting, and live Return-to-Start guidance.
- **Background Foreground Tracking:** Dedicated `WalkTrackingService` keeps step counting, duration, and GPS tracking reliable while the screen is off or backgrounded.

### ⚡ Real-Time Live Duels
- **Challenge Friends:** Send customizable duel offers (step target, round-trip/one-way, optional live location sharing).
- **Waiting Lobby & Simultaneous Launch:** Once accepted, both players launch into the live race map together with real-time progress bars, opponent map pins, and in-duel chat.
- **Head-to-Head Results & Rematch:** Atomic completion handling, side-by-side step/calorie/duration comparison, and one-tap rematch.

### 👥 Social Community & Messaging
- **Verified Activity Feed:** Publish completed workouts directly to the community feed with likes and branded social share cards (Instagram, WhatsApp, X).
- **Friends System:** Send, accept, or decline friend requests and challenge friends directly.
- **Real-Time Chat:** Global Lounge plus private 1-on-1 direct messaging rooms with inline duel invites.
- **Walkers Leaderboard:** Track top walkers across the community.

### 📊 Profile, Analytics & Adaptive UI
- **Activity Heatmap & Metrics:** Daily step/calorie stats, active days, BMI calculation, and profile photo support.
- **Theme & Form-Factor Support:** Light, Dark, and System themes with edge-to-edge UI and adaptive layouts (`NavigationBar` on phones, `NavigationRail` and multi-column layouts on foldables/tablets).

---

## 🛠️ Tech Stack

| Layer | Technologies |
|---|---|
| **Language & UI** | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Adaptive Layouts |
| **Maps & Routing** | MapLibre Android SDK, OpenFreeMap (OpenStreetMap 3D vector tiles), OSRM, Overpass API |
| **Networking** | Retrofit 2, OkHttp 4 |
| **Location & Background** | Fused Location Provider (`play-services-location`), Foreground Service (`WalkTrackingService`), WorkManager |
| **Backend & Security** | Firebase Authentication, Cloud Firestore (real-time listeners & `firestore.rules`), Firebase Analytics |

---

## 📸 Screenshots

> 📄 Looking for a single printable catalog? View **[Walk2Lose_App_Screenshots.pdf](Walk2Lose_App_Screenshots.pdf)** (all 25 screens in one PDF).

### Launch, Onboarding & Auth

| Splash | Onboarding 1 | Onboarding 2 | Onboarding 3 |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01_splash.jpg" width="190" alt="Splash Screen"/> | <img src="docs/screenshots/02_onboarding_step1.jpg" width="190" alt="Onboarding Step 1"/> | <img src="docs/screenshots/03_onboarding_step2.jpg" width="190" alt="Onboarding Step 2"/> | <img src="docs/screenshots/04_onboarding_step3.jpg" width="190" alt="Onboarding Step 3"/> |

| Onboarding 4 | Login | Registration |
| :---: | :---: | :---: |
| <img src="docs/screenshots/05_onboarding_step4.jpg" width="190" alt="Onboarding Step 4"/> | <img src="docs/screenshots/05a_login.jpg" width="190" alt="Login Screen"/> | <img src="docs/screenshots/05b_register.jpg" width="190" alt="Registration Screen"/> |

### Discover, 3D Map & Challenge Flow

| Discover (Home) | Route Type Sheet | 3D Route Preview | Active Walk HUD |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/06_main_discover.jpg" width="190" alt="Main Screen"/> | <img src="docs/screenshots/07_route_type_sheet.jpg" width="190" alt="Route Type Sheet"/> | <img src="docs/screenshots/08_challenge_map.jpg" width="190" alt="3D Route Preview"/> | <img src="docs/screenshots/09_challenge_active_walk.jpg" width="190" alt="Active Walk Tracking"/> |

| Solo Completion | Duel Result Comparison | Incomplete Walk |
| :---: | :---: | :---: |
| <img src="docs/screenshots/10a_finish_solo.jpg" width="190" alt="Solo Finish Screen"/> | <img src="docs/screenshots/10_finish_duel.jpg" width="190" alt="Duel Comparison Finish"/> | <img src="docs/screenshots/10b_incomplete.jpg" width="190" alt="Incomplete Walk Summary"/> |

### Community (Social) & Chat

| Community Feed | Friends | Chat Directory | Chat Room | Leaderboard |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/11_social_feed.jpg" width="165" alt="Social Feed"/> | <img src="docs/screenshots/12_social_friends.jpg" width="165" alt="Friends Tab"/> | <img src="docs/screenshots/13_social_chats.jpg" width="165" alt="Chat Directory"/> | <img src="docs/screenshots/14_chat_room.jpg" width="165" alt="Chat Screen"/> | <img src="docs/screenshots/15_social_leaderboard.jpg" width="165" alt="Leaderboard"/> |

### Live Duels & Profile

| Live Duels | Send Duel Offer | Duel Waiting Lobby |
| :---: | :---: | :---: |
| <img src="docs/screenshots/16_duels.jpg" width="190" alt="Duels Screen"/> | <img src="docs/screenshots/17_send_duel_offer_sheet.jpg" width="190" alt="Send Challenge Offer Sheet"/> | <img src="docs/screenshots/18_duel_waiting.jpg" width="190" alt="Duel Waiting Lobby"/> |

| Profile Overview | Heatmap & Settings | Edit Profile |
| :---: | :---: | :---: |
| <img src="docs/screenshots/19_profile.jpg" width="190" alt="Profile Overview"/> | <img src="docs/screenshots/19b_profile_settings.jpg" width="190" alt="Profile Heatmap and Settings"/> | <img src="docs/screenshots/20_edit_profile.jpg" width="190" alt="Edit Profile"/> |

---

## 🚀 Getting Started

1. **Clone the repository**
   ```bash
   git clone https://github.com/melihceliktas/walk2lose.git
   ```
2. **Firebase Setup**
   - Place your Firebase `google-services.json` in `app/google-services.json`.
   - Enable **Firebase Authentication** (Email/Password) and **Cloud Firestore**.
   - Deploy security rules from [`firestore.rules`](firestore.rules) using Firebase CLI (`firebase deploy --only firestore:rules`).
3. **Build & Run**
   - Open the project in **Android Studio** and run the `:app` module on a device or emulator (minSdk `24`, targetSdk `35`, compileSdk `37`).
   - Grant Location, Activity Recognition, and Notification permissions for full route & step tracking.

---

## 📄 License

Distributed under the **GNU General Public License v3.0**. See [`LICENSE`](LICENSE) for details.

## 👤 Developer

**Melih Çeliktaş**  
[LinkedIn](https://www.linkedin.com/in/melih-%C3%A7elikta%C5%9F-77880218a/)
