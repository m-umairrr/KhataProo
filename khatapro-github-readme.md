# 📒 KhataPro

**Smart Business, Inventory & Udhaar Management System for Local Shopkeepers**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white) ![Language](https://img.shields.io/badge/Language-Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white) ![UI](https://img.shields.io/badge/UI-Material_Design_3-757575?style=for-the-badge&logo=materialdesign&logoColor=white) ![Database](https://img.shields.io/badge/Local_DB-Room_\(SQLite\)-003B57?style=for-the-badge&logo=sqlite&logoColor=white) ![Backend](https://img.shields.io/badge/Backend-Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)

---

## 📌 Project Overview

Across Pakistan's retail and neighborhood *kiryana* ecosystem, thousands of small shopkeepers still rely on traditional paper notebooks (*kacha khata*) to track customer credit (*udhaar*), supplier payments, daily cash inflows, and shelf inventory. Manual ledger keeping is error-prone, vulnerable to physical loss or damage, and lacks real-time visibility into outstanding receivables, profit margins, or impending stockouts.

**KhataPro** is an **offline-first Android application built in Java** that digitizes daily bookkeeping, credit recovery, and inventory control for local merchants. By combining multilingual support (**Urdu, Roman Urdu, and English**), voice-driven transaction entry, OCR bill scanning, and predictive business insights, KhataPro eliminates manual calculations while remaining intuitive for non-technical shopkeepers.

---

## ✨ Core Features & Smart Differentiators

### 🧾 Core Bookkeeping & Operations

* **Digital Customer Khata:** Dedicated customer profiles with running *udhaar*/payment logs and instant auto-calculated balances.
* **Inventory & Low-Stock Alerts:** Real-time stock tracking with automated threshold alerts before high-demand items run out.
* **Digital Invoices & Expense Logs:** Generate itemized sales bills, track shop overheads (rent, electricity, transport), and compute daily net profit/loss.
* **Multilingual Interface:** Seamless switching between **Urdu**, **Roman Urdu**, and **English** for localized accessibility.
* **PDF Reports & Multi-Device Sync:** Exportable ledger statements and cloud synchronization across Android devices.

### 🤖 AI & Smart Differentiators

* **AI Voice Khata:** Speak naturally in Urdu/Roman Urdu (e.g., *"Ali ko 500 rupay ka udhaar likh do"*) to auto-fill entries with a confirmation prompt.
* **Smart Business Assistant:** Natural-language Q&A answering *"How much did I earn today?"* or *"Who owes me the most?"*
* **Payment Risk Indicator:** Flags chronically overdue accounts based on historical payment delays as a soft advisory cue.
* **Smart Stock Prediction:** Forecasts imminent stock depletion using rolling historical sales velocity.
* **WhatsApp Digital Receipts:** 1-tap receipt sharing and payment reminders via WhatsApp.
* **Offline-First Architecture:** Full local operation without internet, with automatic background sync upon reconnection.

---

## 📱 Application Screen Architecture (12 Modules)

KhataPro is structured around 12 streamlined Android screens designed for minimal taps and rapid counter-side checkout:

| \# | Module / Screen | Description |
| --- | --- | --- |
| 1 | **Login / Signup** | Phone OTP & email authentication via Firebase Auth with biometric/PIN quick-lock & role-based access (Owner / Staff). |
| 2 | **Business Setup** | One-time onboarding for shop name, currency, preferred language, and opening cash balance. |
| 3 | **Business Health Dashboard** | Central hub displaying today's sales, expenses, estimated profit, total *udhaar*, and stock value. |
| 4 | **Customer List** | Searchable directory showing each customer's net receivable/payable badge and risk indicator. |
| 5 | **Customer Ledger** | Chronological timeline of credit/payments, running balance, PDF export, and WhatsApp reminder trigger. |
| 6 | **Add Transaction** | Dual-mode entry supporting keypad input and AI Voice Khata parsing with confirmation prompt. |
| 7 | **Inventory Management** | Categorized product catalog displaying current stock levels, unit costs, and low-stock highlights. |
| 8 | **Add / Edit Products** | Barcode/SKU entry, purchase/sale pricing, reorder thresholds, and ML Kit OCR bill import. |
| 9 | **Sales & Digital Invoices** | Quick point-of-sale billing that automatically deducts stock and logs cash or *udhaar* sales. |
| 10 | **Expense Management** | Log daily operational costs (rent, electricity, transport) for accurate net profit calculation. |
| 11 | **Reports & Analytics** | Interactive `MPAndroidChart` visuals for revenue trends, top debtors, and slow-moving stock. |
| 12 | **Backup & Settings** | Manual/automatic cloud sync status, local database backup/restore, and language preferences. |

---

## 🛠️ Technical Stack & Architecture

To guarantee zero downtime in shops with unstable mobile data, KhataPro implements a **Repository Pattern** backed by a local **SQLite/Room** single source of truth synchronized asynchronously with **Firebase**:

| Architectural Layer | Selected Technology | Role & Implementation Details |
| --- | --- | --- |
| **Core Language & IDE** | Java (Android Studio) | Native Android SDK development using **MVVM** architecture, `LiveData`, and **Material Design 3**. |
| **Local Persistence** | Room Database (SQLite) | Offline-first storage for customers, ledgers, products, and sync-queue flags. |
| **Cloud Sync & Auth** | Firebase Firestore & Auth | Real-time multi-device cloud replication, conflict resolution, and secure user login (Email, Google, Phone OTP). |
| **Media & Backups** | Firebase Storage & iText/PDF | Cloud storage for receipt images, encrypted DB backups, and formatted PDF ledger generation. |
| **Receipt Scanning** | Google ML Kit OCR | Extracts supplier items, quantities, and totals from printed wholesale bills via camera. |
| **Voice Khata Engine** | Android SpeechRecognizer | Captures Urdu/Roman Urdu speech and maps entities (Name, Amount, Udhaar/Payment) via NLP rules. |
| **Data Visualization** | MPAndroidChart | Renders bar, line, and pie charts on the Business Health Dashboard and Analytics screens. |

---

## 🗺️ Development Roadmap (8 Weeks)

| Phase & Duration | Key Engineering Milestones | Deliverables |
| --- | --- | --- |
| **Phase 1: Weeks 1–2** | UI/UX wireframing, Material 3 layouts, Room DB schema design, and Firebase Auth setup. | Interactive XML UI & Local DB |
| **Phase 2: Weeks 3–4** | Core Customer Khata, Udhaar/Payment ledgers, Inventory CRUD, and Sales/Invoice billing. | Functional Offline Bookkeeping |
| **Phase 3: Weeks 5–6** | AI Voice Khata parser, ML Kit OCR bill scanning, Firestore background sync, and WhatsApp sharing. | Smart & Cloud Modules |
| **Phase 4: Weeks 7–8** | MPAndroidChart analytics, Stock/Risk heuristics, Urdu/Roman Urdu localization, and QA testing. | Final Release APK & Report |

---

## 🚀 Getting Started (Installation & Setup)

### Prerequisites

* **Android Studio** (Ladybug / Koala or newer)
* **JDK 11** or higher
* **Android Device / Emulator** running `API 24 (Android 7.0)` or higher
* A **Firebase Project** (Auth, Firestore, and Storage enabled)

### Setup Instructions

1. **Clone the repository:**

   ```bash
   git clone https://github.com/YOUR_USERNAME/KhataPro.git
   cd KhataPro
   ```
2. **Open in Android Studio:**
   * Launch Android Studio $\rightarrow$ **File > Open** $\rightarrow$ select the `KhataPro` project folder.
3. **Configure Firebase:**
   * Go to [Firebase Console](https://console.firebase.google.com/) and register your Android app with package name `com.umair.khatapro`.
   * Add your debug **SHA-1** fingerprint for Google Sign-In (`Gradle > Tasks > android > signingReport`).
   * Enable **Email/Password**, **Google Sign-In**, **Cloud Firestore**, and **Firebase Storage**.
   * Download `google-services.json` and place it inside the `app/` directory.
   * Add your **Web Client ID** inside `app/src/main/res/values/strings.xml`:

     ```xml
     <string name="default_web_client_id">YOUR_WEB_CLIENT_ID</string>
     ```
4. **Sync & Run:**
   * Click **Sync Project with Gradle Files**.
   * Connect your Android device (via USB or Wireless Debugging) or start an Emulator.
   * Click **Run (`Shift + F10`)**.

---

## 👨‍💻 Author & Academic Details

| Field | Details |
| --- | --- |
| **Student Name** | M Umair Saqib |
| **Registration No** | 242201045 |
| **Class / Section** | BSCS-5A |
| **Course** | Mobile Application Development |
| **Submitted To** | Sir Uzair |
| **Department** | Computer Science |
| **Submission Date** | November 25, 2026 |

---

## 📄 License

This project is developed for academic purposes as part of the **Mobile Application Development** coursework.