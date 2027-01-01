# AIR TOUCH

Native Android starter project for an air-gesture control app.

## Current milestone
- Native Android app shell (Kotlin).
- Front camera preview using CameraX.
- Camera permission flow.
- Local-only camera preview; no video upload or recording.
- GitHub Actions workflow configured to build a debug APK.

## Not implemented yet
Hand landmark detection, fingertip cursor, pinch click, air-drag, gesture calibration, and Android Accessibility Service are not implemented in this starter milestone. The current toggle is a UI placeholder and does not perform gesture tracking or system actions.

## Build
Open this repository in Android Studio and run the app, or use the **Actions → Build Android APK** workflow. The APK is uploaded as a workflow artifact after a successful build.

Package: `com.airtouch.app`
