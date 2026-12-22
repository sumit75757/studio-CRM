# Apt Aura Studio CRM (Android)

A native Android photography studio CRM built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase Authentication (Google Sign-In via Credential Manager)**, and **Cloud Firestore**.

## Features

- **Google Sign-In & Auth Gating**: Persistent Google Sign-In powered by Jetpack Credential Manager (`GetSignInWithGoogleOption`) with automatic silent sign-in on launch.
- **Full-Permission Team Invites**: Invite collaborators by Google email with full studio permissions to view, create, edit, and delete inquiries, orders, expenses, and gear. Includes native Android share-sheet invites, pending invite acceptance banner, revoke/remove controls, and multi-studio switching.
- **Studio Dashboard**: Confirmed income, order expenses, accessories spending, net profit, inquiry conversion summary, orders by status, native Compose monthly Income vs. Expenses grouped bar chart, and pending client balance / crew payout lists.
- **Inquiries Pipeline**: Log client leads, search by name, filter by status (`Open`, `Closed-Won`, `Closed-Lost`), one-tap phone dialer, and convert inquiries directly into pre-filled Orders.
- **Orders & Income**: Track `Pending`, `Confirmed`, and `Cancelled` orders with live auto-calculation of balance due, total expenses, and net profit. Includes itemized shoot expenses, one-tap Paid/Pending payout toggles, and cancellation confirmation.
- **Accessories & Gear Tracker**: Separate tracker for studio equipment purchases with this-month, this-year, and all-time totals plus category filtering.
- **Adaptive Layout**: Bottom navigation bar on phones and navigation rail on tablets/foldables.

## Firebase Setup

1. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` match your Firebase project and signing SHA-1/SHA-256 certificates.
2. Deploy `firestore.rules` to your named Firestore database.
3. Optional: To test rules locally, start the Firestore emulator on port `8085` and run:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## Build

```bash
./gradlew :app:assembleDebug
```

> Note: Email/password sign-in from the original web app is omitted in favor of Google Sign-In via Credential Manager; you can enable Email/Password manually in the Firebase Console if needed.
