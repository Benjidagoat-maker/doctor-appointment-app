# Doctor Care (Android)

Native Android application built with Kotlin, Jetpack Compose (Material 3), and Firebase (Authentication & Cloud Firestore as the sole backend database).

## Features

- **Google Sign-In & Role Routing**: Authenticated access via Jetpack Credential Manager (`GetSignInWithGoogleOption`) and Firebase Auth, routing patients to the discovery & booking experience and administrators (verified against the server-controlled `/admins/{uid}` collection) to the Super Admin Dashboard V22.
- **Find Your Doctor**: Real-time Firestore directory with search by doctor name, specialty, or phone, specialty filter chips, online status indicators, and instant booking entry.
- **Appointment Scheduling**: Doctor profile view with working schedule & days-off filtering, calendar picker, 3-column time slot grid via `SlotGenerator`, and atomic Firestore transactions creating the appointment and slot lock (`doctors/{doctorId}/bookedSlots/{slotId}`) together, cross-checked by `firestore.rules`.
- **My Appointments**: Live Upcoming, Past, and Cancelled tabs with 48-hour advance cancellation enforcement and atomic slot-lock release.
- **Super Admin Dashboard V22**: Live user presence monitor, Doctors Directory management (add, toggle availability, delete), and full appointment lifecycle management (create, update status, reschedule, delete).

## Configuration & Admin Setup

- **Firebase Only**: Configured via `app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml`, and `firestore.rules`.
- **Creating an Admin Account**: `admins/{uid}` is strictly unwritable from client apps (`allow create, update, delete: if false`). To grant admin access, open the **Firebase Console -> Cloud Firestore**, select the app database (`ai-studio-android-doctorap-a384b20a-e481-4829-940e-f814a4aa418d`), create a document in the `admins` collection whose Document ID matches the user's Firebase Auth UID, and set `userId` (string), `email` (string), `grantedBy` (string), and `createdAt` (timestamp).
## Download

Open the repository's **[Releases](https://github.com/Benjidagoat-maker/doctor-appointment-app/releases)** page and choose the latest release:

- **Android:** download `DoctorCare-Android.apk`, then open it on your Android device to install. If prompted, allow your browser or file manager to install apps from that source.
- **Web:** download `DoctorCare-Web.zip`, extract it, and serve the files from a static web host.
