# Apt Aura Studio CRM

A mobile-first photography studio CRM built with React (Vite + React Router), Tailwind CSS, Zustand, Recharts, and Firebase (Firestore, Firebase Auth, Firebase Hosting).

## Features

- **Mobile-first PWA**: Installable ("Add to Home Screen"), bottom tab navigation on mobile, left sidebar on desktop, 44px+ tap targets, and `inputmode="decimal"` on all currency inputs.
- **Persistent Studio-Owner Login**: Email/password authentication via Firebase Auth with local persistence.
- **Inquiries Pipeline**: Log client leads, filter by status (`Open`, `Closed-Won`, `Closed-Lost`), search by client name, and convert inquiries directly into pre-filled Orders.
- **Orders & Income**: Track `Pending`, `Confirmed`, and `Cancelled` orders with live auto-calculation of `balanceDue`, `totalExpenses`, and `netProfit`. Cancelling an order requires confirmation and excludes it from dashboard income/profit totals while keeping it visible for records.
- **Accessories & Gear Tracker**: Separate tracker for studio equipment purchases with monthly, yearly, and all-time totals.
- **Dashboard**: Inquiry conversion rate, order counts by status, confirmed income vs. expenses chart by month, net profit, and pending client/vendor payments.

## Setup

### 1. Configure `.env`

Copy `.env.example` to `.env` and fill in your Firebase project credentials from **Project Settings → Your apps → Web app**:

```bash
cp .env.example .env
```

Required variables:
- `VITE_FIREBASE_API_KEY`
- `VITE_FIREBASE_AUTH_DOMAIN`
- `VITE_FIREBASE_PROJECT_ID`
- `VITE_FIREBASE_STORAGE_BUCKET`
- `VITE_FIREBASE_MESSAGING_SENDER_ID`
- `VITE_FIREBASE_APP_ID`

### 2. Enable Firebase Services

In the Firebase Console for your project:
1. **Authentication**: Enable **Email/Password** sign-in and create your studio-owner user account.
2. **Firestore Database**: Create a Firestore database and deploy `firestore.rules`.

### 3. Run Locally

```bash
npm install
npm run dev
```

## Deploy to Firebase Hosting

```bash
npm run build
firebase deploy
```
