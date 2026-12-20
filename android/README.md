# Android Client (Kotlin + Jetpack Compose)

Develop **locally** in Android Studio + Android SDK (emulator or physical device).
Run the backend stack via `make up` in the repo root — you do **not** need JDK/Gradle for backend installed locally.

## Connecting to Local Backend (V.5)
The app must allow changing the backend URL at runtime (e.g. from Settings / Login screen):
- Android Emulator → `http://10.0.2.2:8080`
- Physical phone (same Wi-Fi) → `http://<host-LAN-IP>:8080`

Allow cleartext HTTP in `network_security_config.xml` for local/dev testing.
Always send headers on every API request (V.6):
- `X-Platform: Android`
- `X-Device: <Build.MANUFACTURER> <Build.MODEL>`
- `X-App-Version: <versionName>`

## Google Sign-In (Credential Manager)
- Do **not** commit any `*.keystore` / `*.jks` file to git.
- Each Android developer shares their debug SHA-1 fingerprint to register in Google Cloud Console.
- Pass the **Web OAuth 2.0 Client ID** as `serverClientId` so the backend can verify the ID token.

## Planned Stack
- Jetpack Compose + Navigation Compose + MVVM + Koin
- Retrofit + OkHttp (dynamic base URL interceptor, JWT refresh interceptor, device metadata headers)
- `kotlinx.serialization` (`converter-kotlinx-serialization`)
- DataStore + Tink / EncryptedSharedPreferences
- Media3 / ExoPlayer + `MediaSessionService`
- FusedLocationProvider
- Bonuses (after mandatory is perfect): Room + WorkManager + Media3 SimpleCache (Offline), AltBeacon (iBeacon)
