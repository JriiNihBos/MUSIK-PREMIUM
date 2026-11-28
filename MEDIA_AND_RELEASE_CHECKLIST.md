# Media / release checklist

- Online discovery currently uses Jamendo API in the prototype. Replace the sample client ID with an app-specific registered client ID and comply with the provider's current API terms and each track's license.
- Spotify catalog metadata is not a blanket license to stream Spotify audio in this app.
- A Media3 dependency is included as groundwork, but a full MediaSession foreground service, lock-screen controls, audio focus, headset controls, and notification lifecycle still need implementation and device testing.
- Current local playlist data is stored on-device. Firestore schema and security rules are not deployed.
- No signing key is included. Create and protect a release keystore privately; never commit it to a public repository.
- Build and test debug APK on Android 7, 8, 9, 10, 11, 12, 13, and 14 devices/emulators.
- Test network failure, audio interruptions, rotation/process recreation, storage permissions, and background restrictions.
