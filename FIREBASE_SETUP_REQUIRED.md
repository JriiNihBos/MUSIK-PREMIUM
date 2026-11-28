# Firebase setup required before real accounts / public playlists

This project now declares Firebase Auth and Firestore dependencies, but no Firebase project can be provisioned from this workspace.

1. Create a Firebase project in the Firebase Console.
2. Register Android app package: `com.k4rma.musikpremium`.
3. Download the app-specific `google-services.json`.
4. Put it at `app/google-services.json` (do not share it publicly).
5. Add Google Services Gradle plugin to the root and app Gradle files as instructed by the current Firebase Android setup documentation.
6. Enable Email/Password and Google sign-in providers in Firebase Authentication.
7. Create Firestore and deploy restrictive security rules. Do not use public read/write rules.
8. For public playlists, use authenticated owner checks; guests must not be able to write, follow, or like.

Until this setup is completed, Firebase login and cross-device public playlists are NOT active. Dependencies alone do not activate authentication or a backend.
