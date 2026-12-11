# MC Launcher (starter)

Android launcher skeleton covering phases 1-3 of the outline. Not compiled or tested yet.

## Open it
1. Open this folder in Android Studio (Koala or newer). It will generate the Gradle wrapper and sync.
2. In `ui/MainViewModel.kt`, set `clientId` to your own Azure app registration
   (public client, supports personal Microsoft accounts, device-code flow enabled).
3. Run on a device or emulator (API 26+).

## What works (once built)
- Bottom-nav UI: Home, Versions, Accounts, Settings, Logs
- Version list from Mojang's version manifest (releases, optional snapshots/old)
- Download of the client jar with SHA-1 verification
- Microsoft -> Xbox -> XSTS -> Minecraft login via device code; ownership check

## Not done
- Libraries and asset downloads (phase 2 remainder)
- Java runtime, classpath, renderer bridge, touch controls (phases 4-5): see `launch/LaunchEngine.kt`.
  PojavLauncher (open source) is the reference for these.
- Token persistence/refresh, profiles storage

Java Edition requires a purchased account. This project uses official login only.
