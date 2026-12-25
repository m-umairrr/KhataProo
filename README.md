# KhataPro

**Smart Business, Inventory & Udhaar Management System for Local Shopkeepers**

KhataPro is an offline-first Android application built in Java that digitizes daily bookkeeping, customer credit (udhaar), supplier payments, and shelf inventory for local shopkeepers and kiryana stores.

## Project Information
- **Student Name:** M Umair Saqib
- **Registration No:** 242201045
- **Class / Section:** BSCS-5A
- **Course:** Mobile Application Development
- **Submitted To:** Sir Uzair
- **Department:** Computer Science
- **Submission Date:** November 25, 2026

## Key Features
- **Digital Customer Khata:** Track customer udhaar/payments with auto-calculated running balances.
- **Inventory & Low-Stock Alerts:** Real-time stock tracking with automated threshold alerts.
- **Digital Invoices & Expenses:** Generate itemized bills, log shop expenses, and calculate daily profit/loss.
- **Multilingual Support:** Switch easily between Urdu, Roman Urdu, and English.
- **AI Voice Khata:** Speak in Urdu or Roman Urdu (e.g., "Ali ko 500 rupay ka udhaar likh do") to add entries.
- **OCR Bill Scanning:** Extract items and totals from printed bills using Google ML Kit OCR.
- **Smart Insights:** Payment risk indicators for overdue accounts and stock depletion prediction.
- **WhatsApp Receipts & PDF Export:** 1-tap receipt sharing and exportable PDF ledger statements.
- **Offline-First Sync:** Works offline with Room Database (SQLite) and auto-syncs with Firebase.
- **Role-Based Auth:** Separate Shopkeeper and Staff accounts with Email/Password and Google Sign-In.

## Tech Stack
- **Language & IDE:** Java (Android Studio)
- **Architecture:** MVVM, Repository Pattern, LiveData, Material Design 3
- **Local Database:** Room Database (SQLite)
- **Backend & Cloud:** Firebase Authentication, Cloud Firestore, Firebase Storage
- **Smart & Media Tools:** Google ML Kit OCR, Android SpeechRecognizer, MPAndroidChart, iText/PDF

## App Modules (12 Screens)
1. Login / Signup
2. Business Setup
3. Business Health Dashboard
4. Customer List
5. Customer Ledger
6. Add Transaction (Keypad & Voice)
7. Inventory Management
8. Add / Edit Products (with OCR Import)
9. Sales & Digital Invoices
10. Expense Management
11. Reports & Analytics
12. Backup & Settings

## How to Run
1. Open the `KhataPro` project folder in Android Studio.
2. Add your `google-services.json` from Firebase Console into the `app/` folder.
3. Enable Email/Password, Google Sign-In, Firestore Database, and Firebase Storage in Firebase.
4. Add your Web Client ID to `app/src/main/res/values/strings.xml`.
5. Sync Gradle and run the app on your Android phone or emulator.

## License
Developed as part of BSCS-5A Mobile Application Development coursework.
```[cite: 45]
