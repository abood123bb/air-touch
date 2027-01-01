# AIR TOUCH

Native Android air-gesture controller using Kotlin, CameraX, MediaPipe Tasks Vision and Android AccessibilityService.

## Implemented
- Front camera preview.
- On-device MediaPipe Hand Landmarker with 21 landmarks and one-hand tracking.
- Smoothed index fingertip cursor in the camera preview.
- Palm-normalized pinch detection with separate engage/release thresholds.
- Tap dispatch through Android AccessibilityService after the user enables it.
- Camera frames are processed locally; no video upload or recording.
- CI downloads the official Google model and checks its SHA-256.

## Not yet implemented / requires device validation
- Floating cursor over other apps.
- Continuous drag, system-wide scroll, zoom, back/home gestures.
- Calibration screen and background camera foreground-service mode.
- Actual coordinate mapping on each phone/display size and manufacturer.
Accessibility gesture dispatch can vary by Android version and target app. Do not treat this milestone as a fully validated hands-free controller until tested on a physical device.

## Build
GitHub Actions builds on pushes to main and can be run manually. Download the AIR-TOUCH-debug-apk artifact after a successful run.

## Privacy
Camera frames and landmarks stay on-device. No account, analytics, upload or video storage.

## References
- Google Android Hand Landmarker sample: https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/hand_landmarker/android
- Official pinned model: https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task
- Android AccessibilityService: https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- Android gesture guide: https://developer.android.com/guide/topics/ui/accessibility/service