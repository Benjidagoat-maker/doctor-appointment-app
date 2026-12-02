# Doctor Care (Flutter — Android & Web)

Cross-platform **Flutter (Dart)** application for **Android** and **Web**, powered by **Firebase Authentication** (Google Sign-In) and **Cloud Firestore** (named database `ai-studio-android-doctorap-a384b20a-e481-4829-940e-f814a4aa418d`).

## Features

- **Google Sign-In & Role Routing**: Authenticated access via Google Sign-In and Firebase Auth, routing patients to the discovery & booking experience and administrators (verified against the supervisor email `kenjirobenji@gmail.com` and the `/admins/{uid}` collection) to the Admin & Supervisor Dashboard.
- **Find Your Doctor**: Real-time Firestore directory with search by doctor name, specialty, or phone, specialty filter chips, availability indicators, and instant booking entry.
- **Appointment Scheduling**: Doctor profile view with working schedule & days-off filtering, calendar picker, 3-column time slot grid via `SlotGenerator`, and atomic Firestore transactions creating the appointment and UTC slot lock (`doctors/{doctorId}/bookedSlots/{yyyyMMddHHmm}`) together, cross-checked by `firestore.rules`.
- **My Appointments**: Live Upcoming, Past, and Cancelled tabs with 48-hour advance cancellation enforcement and atomic slot-lock release.
- **Supervisor & Admin Dashboard**: Live user presence monitor, supervisor admin delegation (`+ Add Admin`, `Make Admin` / `Revoke`), Doctors Directory management (add, toggle availability, delete), and full appointment lifecycle management (create, update status, reschedule, delete).

## Configuration & Admin Setup

- **Firebase Project**: `gen-lang-client-0468044986` configured via `lib/firebase_options.dart`, `android/app/google-services.json`, `web/index.html`, `.firebaserc`, and `firestore.rules`.
- **Named Firestore Database**: All Firestore operations explicitly bind to `ai-studio-android-doctorap-a384b20a-e481-4829-940e-f814a4aa418d` via `FirebaseFirestore.instanceFor(app: Firebase.app(), databaseId: ...)`.
- **Supervisor & Admins**: `kenjirobenji@gmail.com` (verified email) is the sole default Supervisor and can grant or revoke admin privileges directly from the dashboard's **Users** tab (`/admins/{uid}`).

## Download & Installation

Download the latest release builds from **[Latest Release](https://github.com/Benjidagoat-maker/doctor-appointment-app/releases/latest)** or browse all versions on the **[Releases](https://github.com/Benjidagoat-maker/doctor-appointment-app/releases)** page.

### Android (`DoctorCare-Android.apk`)
1. Download `DoctorCare-Android.apk` from the **[Latest Release](https://github.com/Benjidagoat-maker/doctor-appointment-app/releases/latest)**.
2. Open the downloaded `.apk` file on your Android device (Android 7.0 / API 24 or higher).
3. If prompted, allow your browser or file manager to install apps from unknown sources, then tap **Install**.

### Web (`DoctorCare-Web.zip`)
1. Download `DoctorCare-Web.zip` from the **[Latest Release](https://github.com/Benjidagoat-maker/doctor-appointment-app/releases/latest)**.
2. Extract the archive into a folder on your machine or web server.
3. Serve the extracted folder from any static web host (e.g., Firebase Hosting, Nginx, Netlify, or locally with `npx serve .` or `python -m http.server 8080`). Do not open `index.html` directly via `file://`, as Firebase Auth and service workers require an `http://` or `https://` origin.
