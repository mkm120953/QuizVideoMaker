# Quiz Video Maker (Android)

Android Studio starter project for generating multi-question quiz videos as MP4.

## Included in this revision
- Add multiple questions with four options and select the correct answer.
- Configure countdown (5–30 seconds) and answer-reveal duration (2–8 seconds).
- Export in 9:16 (1080×1920) or 16:9 (1920×1080), H.264 MP4 at 30 FPS.
- Choose Botanical Green or Midnight Blue video theme.
- Hindi and English text rendered with Android's system sans-serif font; question lines are wrapped by measured width.
- Animated circular countdown indicator and correct-answer highlight.
- Save the rendered video to Movies/QuizVideoMaker.

## Build
1. Install Android Studio (Ladybug or newer) and Android SDK 35.
2. Open this folder in Android Studio.
3. Allow Gradle sync.
4. Connect an Android device or start an emulator (API 26+).
5. Press Run.

## Important
This is a source-code starter project, not a compiled or tested release APK. The MP4 renderer uses Android MediaCodec/MediaMuxer; device encoder support and rendering performance vary. Test on a physical Android device. The current export is silent; background music/audio mixing is not yet implemented. Long exports should be tested with short quizzes first.

## Build an APK using GitHub Actions (no laptop required)

1. Create a new GitHub repository named `QuizVideoMaker`.
2. Upload the contents of this project into the repository (including the hidden `.github/workflows/build-apk.yml` file).
3. Open the repository's **Actions** tab and select **Build QuizVideoMaker APK**.
4. If prompted, enable workflows, then tap **Run workflow**.
5. Wait for the run to finish. Open the successful run, scroll to **Artifacts**, and download `QuizVideoMaker-debug-apk`.
6. Extract the downloaded ZIP on your Android phone, tap `app-debug.apk`, and allow installation from that source if Android asks.

The workflow builds a debug APK. The first build may fail if the source has compile errors; a successful green workflow run is required before installing. This workflow does not sign a Play Store release APK.
