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

## Android API Contract — Authentication

The Android app supports:

```text
POST /api/v1/auth/register
POST /api/v1/auth/login
POST /api/v1/auth/logout
POST /api/v1/auth/refresh
POST /api/v1/auth/google
```

Register request:

```json
{
  "email": "user@example.com",
  "password": "StrongPassword123!",
  "displayName": "User"
}
```

Registration returns `201 Created` with the user summary. The account must verify its email before login.

## Android Media3 Player

The Android app uses Media3 `ExoPlayer` with `MediaSessionService`.

The player resolves media paths against the runtime Backend URL:

```text
<backend-url>/media/tracks/<filename>
```

Example:

```text
http://10.64.200.49:8080/media/tracks/Fur_Elise.ogg
```

The current demo catalog uses these files from `media/tracks/`:

- `Fur_Elise.ogg`
- `La_Marseillaise.ogg`
- `Little_Glass_Men_-_09_-_Bright_Night_020617_L2.ogg`
- `Ludwig_van_Beethoven_-_sonata_no._14_in_c_sharp_minor_'moonlight',_op._27_no._2_-_i._adagio_sostenuto.ogg`
- `Moonlight_-_Clair_de_Lune_(As_the_rememberance_of_Sir_Debussy.ogg`
- `Mozart_-_Eine_kleine_Nachtmusik_-_1._Allegro.ogg`

The player supports play/pause, seek, previous, next, and a six-track playlist.

## Android Track Vote

The Android Track Vote screen supports:

- Track search from `GET /api/v1/tracks`
- Event listing and creation
- Event queue loading
- Vote and unvote
- Live queue updates through `ws-ticket` and `/ws`
- Exponential WebSocket reconnect from 1s to 30s
- REST queue refresh after WebSocket reconnect

The WebSocket client subscribes using:

```json
{
  "type": "subscribe.event",
  "payload": {
    "eventId": "uuid"
  }
}
```

## Android Playlist Editor

The Playlist Editor screen supports:

- Playlist listing, creation, rename, and deletion
- Track search and add
- Track remove
- Move up/down with optimistic-lock version checks
- `409 Conflict` handling with the latest server snapshot
- Live playlist updates through `ws-ticket` and `/ws`

The WebSocket client subscribes using:

```json
{
  "type": "subscribe.playlist",
  "payload": {
    "playlistId": "uuid"
  }
}
```

## Android API Contract — Profile, Friends, and Devices

The Android client uses the following endpoints.

### Base URL

- API prefix: `/api/v1`
- Emulator: `http://10.0.2.2:8080`
- Physical phone: `http://<host-LAN-IP>:8080`

Every request must use:

```text
Authorization: Bearer <accessToken>
X-Platform: Android
X-Device: <Build.MANUFACTURER> <Build.MODEL>
X-App-Version: <versionName>
```

### Profile

#### Get current profile

```text
GET /api/v1/me
```

Expected response (`200 OK`):

```json
{
  "id": "uuid",
  "email": "user@example.com",
  "displayName": "User",
  "emailVerified": true,
  "publicBio": "Public text",
  "avatarUrl": "https://example.com/avatar.png",
  "friendsInfo": "Friends-only text",
  "privateInfo": "Private text",
  "musicPreferences": ["rock", "jazz"],
  "version": 0,
  "createdAt": "2026-12-27T12:00:00Z",
  "updatedAt": "2026-12-27T12:00:00Z"
}
```

Nullable fields: `publicBio`, `avatarUrl`, `friendsInfo`, and `privateInfo`.

#### Update current profile

```text
PATCH /api/v1/me
Content-Type: application/json
```

Request body:

```json
{
  "displayName": "User",
  "publicBio": "Public text",
  "avatarUrl": "https://example.com/avatar.png",
  "friendsInfo": "Friends-only text",
  "privateInfo": "Private text",
  "musicPreferences": ["rock", "jazz"]
}
```

Expected response (`200 OK`): the same profile object as `GET /api/v1/me`.

The Android client sends `null` for empty optional fields and sends `musicPreferences` as a list of unique strings.

#### Get another user's privacy-filtered profile

```text
GET /api/v1/users/{id}
```

- Owner: receives the complete profile.
- Accepted friend: receives public fields plus `friendsInfo`.
- Other user: receives only public fields.
- `email`, `emailVerified`, `friendsInfo`, and `privateInfo` may be `null`.

### Friends

```text
GET    /api/v1/friends
GET    /api/v1/friends/requests
POST   /api/v1/friends/requests/{userId}
POST   /api/v1/friends/requests/{friendshipId}/accept
POST   /api/v1/friends/requests/{friendshipId}/reject
DELETE /api/v1/friends/{userId}
```

Friendship response:

```json
{
  "id": "uuid",
  "status": "PENDING",
  "requester": {
    "id": "uuid",
    "displayName": "User",
    "avatarUrl": null
  },
  "addressee": {
    "id": "uuid",
    "displayName": "Other User",
    "avatarUrl": null
  },
  "createdAt": "2026-12-27T12:00:00Z",
  "updatedAt": "2026-12-27T12:00:00Z"
}
```

Statuses: `PENDING`, `ACCEPTED`, `REJECTED`.

### Devices

```text
GET    /api/v1/devices
POST   /api/v1/devices
PATCH  /api/v1/devices/{id}
DELETE /api/v1/devices/{id}
```

Register/update request:

```json
{
  "clientDeviceId": "android-device-id",
  "name": "Pixel 8",
  "platform": "Android",
  "appVersion": "1.0"
}
```

`POST /api/v1/devices` is an upsert: the same `clientDeviceId` updates the existing device and `lastSeenAt`.

`PATCH /api/v1/devices/{id}` accepts optional `name`, `platform`, and `appVersion`.

Device response:

```json
{
  "id": "uuid",
  "clientDeviceId": "android-device-id",
  "name": "Pixel 8",
  "platform": "Android",
  "appVersion": "1.0",
  "lastSeenAt": "2026-12-27T12:00:00Z",
  "createdAt": "2026-12-27T12:00:00Z"
}
```

## Planned Stack
- Jetpack Compose + Navigation Compose + MVVM + Koin
- Retrofit + OkHttp (dynamic base URL interceptor, JWT refresh interceptor, device metadata headers)
- `kotlinx.serialization` (`converter-kotlinx-serialization`)
- DataStore + Tink / EncryptedSharedPreferences
- Media3 / ExoPlayer + `MediaSessionService`
- FusedLocationProvider
- Bonuses (after mandatory is perfect): Room + WorkManager + Media3 SimpleCache (Offline), AltBeacon (iBeacon)
