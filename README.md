# Roxe Dagen

Native Android Kotlin starter project, package `com.roxedagen.optimizer`, minSdk 29 (Android 10).

## Build with GitHub Actions
1. Create a GitHub repository and upload this project.
2. Ensure the default branch is `main`.
3. Open **Actions** → **Build Roxe Dagen APK** → **Run workflow**.
4. Download artifact `Roxe-Dagen-debug` after the workflow succeeds.

## Shizuku setup
1. Install Shizuku from its official GitHub page: https://github.com/RikkaApps/Shizuku
2. Start its service using Wireless debugging or root.
3. Open Roxe Dagen → **Minta izin Shizuku** → approve the permission dialog.
4. Use the app's status panel to confirm connection and permission.

The app uses the real Shizuku API (`dev.rikka.shizuku:api` and provider). Shizuku is a separate service and is not bundled into this APK.

## Important limitations
- ADB access in this app is provided through Shizuku's authorized shell service; it is not a second independent wireless-ADB implementation.
- Root mode requires an already rooted device and a root manager granting `su`.
- Android vendors may ignore or reject refresh-rate settings. The app reports command output; command success does not guarantee a hardware/display change.
- Some requested controls (GPU driver selection, arbitrary frame-rate unlocking, LOD/texture controls, forced dark mode, global blur toggles, touch sampling/sensitivity) have no universal public API and are not falsely presented as implemented.
- `pm disable-user` is powerful. Do not disable Android/system packages. Use only with packages you understand.
- This is an initial functional foundation, not a claim that every requested tweak is supported on every device.

## Next engineering steps
- Add device-specific capability probes and structured feature status.
- Add a proper Shizuku `UserService` for long-running operations if needed.
- Implement Settings.Secure/Global writes only after checking the exact setting and device support.
- Add signed release builds and secure keystore handling via GitHub Actions secrets.
