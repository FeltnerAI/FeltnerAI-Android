# FeltnerAI Portal for Android

A native Android client for a [FeltnerAI](../FeltnerAI) server, built with Kotlin and
Jetpack Compose. It is the mobile counterpart to the Tauri desktop Portal: it
authenticates with a portal **bearer token** (no cookies/CSRF), discovers models,
and streams chat generations over Server-Sent Events.

## Features

- Connect to any FeltnerAI server by address, with a server handshake that pulls
  branding (name, accent color, logo) into the UI
- Portal bearer-token login persisted across launches (DataStore)
- Forced first-login password change flow
- Saved chats: list, create, rename, delete
- Streaming generation with live token deltas, **stop**, and **regenerate**
- Per-server model picker (default model honored)
- Light / dark / system theme synced to the account preference
- Sign out, or fully disconnect and switch servers

## Requirements

- Android Studio (Ladybug or newer) or a JDK 17 + Android SDK 35 command line
- A reachable FeltnerAI server (default dev address `http://<host>:8080`)

> The app enables cleartext HTTP (`usesCleartextTraffic`) because FeltnerAI is
> commonly self-hosted on a LAN without TLS. Point it at an `https://` URL for
> production deployments.

## Build & run

```powershell
# Debug APK
./gradlew :app:assembleDebug

# Install to a connected device/emulator
./gradlew :app:installDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

`local.properties` must contain your `sdk.dir`. Android Studio creates this on
first open; the committed value points at the default Windows SDK location.

### Opening in Android Studio

Open the `FeltnerAI-Portal-Android` folder directly (it contains
`settings.gradle.kts`). The JDK toolchain is resolved automatically via the
foojay convention plugin, so no manual JDK setup is required. Let Gradle sync,
then pick the `app` run configuration and Run ▶.

## Release builds & signing

Release artifacts are signed from a keystore described by `keystore.properties`
in the project root (both are git-ignored). Create your own keystore:

```powershell
keytool -genkeypair -v -keystore release.jks -alias feltner-portal `
  -keyalg RSA -keysize 2048 -validity 10000
```

```properties
# keystore.properties
storeFile=release.jks
storePassword=********
keyAlias=feltner-portal
keyPassword=********
```

If `keystore.properties` is absent the release build still compiles but is left
unsigned. With it present:

```powershell
./gradlew :app:assembleRelease   # → app/build/outputs/apk/release/app-release.apk
./gradlew :app:bundleRelease     # → app/build/outputs/bundle/release/app-release.aab
```

The release build runs R8 (minify + resource shrinking); the APK ships at
roughly 1.7 MB. Upload the `.aab` to Google Play; sideload or `adb install` the
`.apk`.

## Architecture

Single-activity Compose app with a small manual DI container — no DI framework.

```
ai.feltner.portal
├─ PortalApplication / AppContainer   Singletons: repository, network, session store
├─ MainActivity / ui/PortalApp        Root composable + auth "gate" routing
├─ data
│  ├─ remote/Dtos.kt                  DTOs mirroring the `feltnerai-api-types` crate
│  ├─ remote/FeltnerApi.kt            Retrofit interface for /api/v1
│  ├─ remote/SseClient.kt            OkHttp SSE streaming → Flow<StreamEvent>
│  ├─ remote/Network.kt              OkHttp/Retrofit factory + bearer interceptor
│  ├─ SessionStore.kt                DataStore-backed base URL + token
│  ├─ Outcome.kt                     Typed success/failure result wrapper
│  └─ PortalRepository.kt            Single API surface for the UI
└─ ui
   ├─ AppViewModel.kt                 Connect → login → password change → chat gate
   ├─ theme/Theme.kt                  Material 3 theme seeded from branding accent
   ├─ screens/                        Connect, Login, ChangePassword, Loading
   └─ chat/                           ChatViewModel + chat screen, drawer, input, bubbles
```

### Talking to the server

The DTOs and routes track the server's `crates/feltnerai-api-types` and the
`/api/v1` router. Key portal-specific behavior:

- Login sends `{ "portal": true }`, so the server returns a `bearer_token` instead
  of a session cookie. `AuthInterceptor` attaches `Authorization: Bearer <token>`.
- Generation posts to `POST /api/v1/chats/{id}/generate` (or `/regenerate`) and
  reads the `started` / `delta` / `completed` / `error` SSE events. The streaming
  OkHttp client uses no read timeout so long generations are not cut off.
- No-content endpoints (logout, password change, delete, stop) return `204`, which
  Retrofit surfaces as a null body — handled by `runApi`.

## Scope

Mirrors the desktop Portal's user-facing surface: this is a chat client, not the
admin console. User/provider/model administration, setup, and branding uploads are
intentionally left to the web/desktop clients.
