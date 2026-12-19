# BLUE CHAT — CONNECT BEYOND LIMITS.

A modern Android messaging app built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Cloud Firestore**, **Firebase Authentication (Google Sign-In)**, **Firebase App Check**, and **Firebase AI Logic (Gemini)**.

## Design & Architecture
- **Approved Visual Identity:** Preserves the 3D glassmorphic Blue (`#1D63FF`), Red (`#EF4444`), Green (`#10B981`), and Purple (`#8B5CF6`) theme, custom adaptive launcher icon, bundled fonts (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), and split-pane wide-screen navigation (`NavigationBar` on phones, `NavigationRail` + split view on tablets).
- **100% Free Messaging (Zero Token System):** The token wallet, balance, ledger, costs, packages, and gating controls have been completely removed. Text messages, voice notes, images, group chats, and AI assistant replies have no messaging charges.
- **Slogan:** `CONNECT BEYOND LIMITS.`

## Provisioned Firebase Backend
- **Project ID:** `gen-lang-client-0822470421`
- **Firestore Database ID:** `ai-studio-android-bluechat-c4db86b4-0d3d-4cf7-a79d-a8f8e391eec6`
- **Configured Products:**
  - Cloud Firestore (real-time sync + hardened zero-trust rules in `firestore.rules`)
  - Firebase Authentication (Google Sign-In via Jetpack `CredentialManager`)
  - Firebase AI Logic (`Firebase.ai` live streaming Gemini assistant — no hardcoded API key)
  - Firebase App Check (Debug provider in debug builds, reCAPTCHA Enterprise in release builds)

## Core Features Implemented
- **Auth & Profile:** Google Sign-In with Credential Manager, unique non-sequential public UID (`BC-XXXX-XXXX`), profile editor, and account data deletion. Private emails live exclusively in `/users/{uid}` and are never exposed in public UID search (`/public_profiles/{uid}`).
- **Real-Time Free Messaging:** Direct chats, groups, live streaming Gemini AI assistant, replies, edits, deletions, reactions, search, pin, mute, archive, custom prism backgrounds, quick emoji bar, on-device Photo Picker previews, and voice note recording/playback.
- **Chat Lock Vault:** Salted SHA-256 PIN protection for locked conversations.
- **Groups:** Create groups with Owner/Admin/Member roles, member management, and rotatable/revocable invite codes enforced by Firestore Security Rules.
- **Calls & Status:** Public gradient status cards and an honest voice/video call interface with runtime `RECORD_AUDIO`/`CAMERA` permission checks.
- **Admin & Moderation:** RBAC-protected Admin Dashboard (`Overview`, `Reports`, `Users`, `External Links`, `App Config` with global announcement & maintenance mode banner, `Audit Log`).
- **External Links:** The 3 owner-supplied URLs (`https://uplcm.com/4/12381511`, `https://uplcm.com/4/12381510`, `https://uplcm.com/4/12401961`) remain optional under **Settings → External Links** with an external-browser confirmation dialog. They are never opened automatically or tied to authentication or rewards.

## Features Requiring Additional Firebase Console / External Setup
The following capabilities require manual setup outside this environment before production use:
- **Email/Password Auth & Email Verification:** Enable the Email/Password sign-in provider in Firebase Console → Authentication → Sign-in method.
- **Cross-Device Media Uploads:** Enable Firebase Storage in Firebase Console and update media send flows to upload picked photos/voice notes instead of on-device previews.
- **Push Notifications:** Enable Firebase Cloud Messaging (FCM) and configure server-side triggers via Cloud Functions.
- **Live Voice/Video Calling:** Configure a WebRTC signaling server and STUN/TURN infrastructure. Calls intentionally show `SETUP REQUIRED` instead of simulating connected calls.

## Building the Debug APK
```bash
./gradlew :app:assembleDebug
```
The compiled debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`
