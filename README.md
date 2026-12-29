# KINO — Create. Connect. Go Viral.

A native Android short-video social media platform built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Firebase Auth (Google Sign-In)**, **Cloud Firestore**, **Firebase AI Logic (Gemini)**, **CameraX**, **Android Photo Picker**, **Room**, and **DataStore**.

## Architecture & Tech Stack
- **UI**: Jetpack Compose + Material 3 with custom bundled Google Fonts (`Syne`, `Plus Jakarta Sans`, `JetBrains Mono`)
- **Theme System**: Dark Mode, Light Mode, and System Default persisted via Jetpack DataStore
- **Navigation**: Adaptive Navigation Compose (5-tab bottom bar with prominent Create action on phones, `NavigationRail` on expanded screens)
- **Authentication**: Google Sign-In exclusively via Jetpack Credential Manager (`GetSignInWithGoogleOption` + silent `GetGoogleIdOption`)
- **Cloud Database**: Cloud Firestore Enterprise (`ai-studio-android-kino-5713f435-7c49-493d-ae70-6c39a4916887`) protected by zero-trust `firestore.rules` (see `firebase-blueprint.json` and `firestore.test.js`)
- **Local Caching**: Room (`drafts`, `watch_history`, `search_history`)
- **Media Capture & Editing**: CameraX preview (lens switch, flash, countdown timer, speed pills), zero-permission Android Photo Picker (`PickVisualMedia`), and live `ColorMatrix` filter/brightness/contrast/saturation/rotation/text overlay editing
- **AI Features**: Firebase AI Logic (`gemini-4-hydrogen` with `ThinkingLevel.LOW` + `gemini-3.5-flash-lite` failover) protected by App Check (no client API keys)
  - AI Caption, Description, Hashtags & Subtitle Script generator
  - Advisory AI Comment Safety Review (human review required)
  - Streaming Gemini Discover Search insights
  - Streaming Gemini Creator Content Coach

## Progress Checklist

### Implemented & Wired
- [x] KINO Branding, Adaptive Launcher Icon, Custom Typography & Generated Artwork
- [x] Splash Screen, 3-Step Onboarding, and Google Sign-In Gate (`key(uid)` scoped ViewModels)
- [x] Dark / Light / System Default Themes persisted with DataStore
- [x] Home Vertical Video Feed (`For You`, `Following`, `Friends`, `Trending`, `Latest`) with double-tap like, single-tap pause/resume, sound toggle, comments/replies/pin/delete, bookmarks, reposts, share count, not-interested, and reporting
- [x] Discover & Search (Creators, Videos, Hashtags, Sounds, Live Rooms, Room search history, Gemini AI insights)
- [x] Create Studio (CameraX preview, flash, switch camera, countdown timer, speed pills, zero-permission Photo Picker)
- [x] Video Edit Studio (Real `ColorMatrix` filters, brightness/contrast/saturation, rotate 90°, text overlay, Room drafts)
- [x] Original & Licensed Sounds Library (Firestore backed)
- [x] Publish Screen (Gemini AI captions/hashtags/subtitles, visibility, privacy toggles, Firestore publish)
- [x] Inbox (Direct Messages, Group Chats, emoji reactions, replies, soft delete, real-time notifications)
- [x] Profile, Edit Profile, Following list, Saved Bookmarks, and Local Drafts
- [x] Creator Studio (Real Firestore analytics + Canvas bar chart + Gemini Content Coach)
- [x] Wallet Ledger & Payout Requests (Paystack / Flutterwave Ghana MoMo architecture, zero raw card storage)
- [x] Live Rooms Signaling & Real-Time Live Chat
- [x] Settings, Privacy Controls, Security Overview, Help & Admin Moderation Console
- [x] Hardened `firestore.rules`, `firebase-blueprint.json`, `firebase.json`, and `firestore.test.js`

### External Services Requiring Additional Setup (Honest Disclosure)
- [ ] **Cloud Video Storage (Firebase Storage / S3 / Cloudflare R2)**: Current posts persist media URIs and metadata in Firestore. Connect object storage for cross-device video file uploads & adaptive HLS transcoding.
- [ ] **Real-Time WebRTC Live Streaming (LiveKit / Agora)**: Live rooms currently sync metadata and real-time chat in Firestore. Configure `LIVEKIT_SERVER_URL` and a server token endpoint for live camera broadcasts.
- [ ] **Payment Settlements (Paystack / Flutterwave GHS MoMo)**: Payout requests are recorded as `PENDING` in Firestore. Configure server-side webhooks to verify and settle transactions.
- [ ] **Push Notifications (FCM) & Additional Auth Providers**: Email/Password, Phone Auth, and background FCM push require manual configuration in the Firebase Console.

## Verification & Testing Commands
- Compile debug APK: `./gradlew :app:compileDebugKotlin`
- Run Firestore rules tests (with emulator running on port `8085`):
  `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
