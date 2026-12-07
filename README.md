# Smart Auto Scroller 3.1 — Android 11+

Automatic progress-bar tracking, no manual selection and no fixed video-duration timer. The detector accumulates movement across frames, including stationary frames between pixel advances. It searches for short and long horizontal bars, including single-pixel and thicker bars. Transparent tracks may be tracked with estimated width when the filled line is near the screen edge; this estimate can be wrong. The status shows candidate count and cumulative movement while searching.

## Build
Extract ZIP contents directly into a clean GitHub repository root, including `.github/workflows/build.yml`. Actions > Build Android APK > Run workflow. After a successful run download the `SmartAutoScroller-Android-v3.1-APK` artifact, extract it and install the APK. If Android reports a signature conflict uninstall the previous version first. Android Studio alternative: JDK 17, SDK 35, Gradle 8.9, AGP 8.7.3 (no wrapper included).

## Use
1. Enable accessibility and tap Open floating controls. Open your video app.
2. Test Swipe checks gesture delivery without progress detection. A successful delivery does not guarantee the target app moved.
3. Start (Auto Detect) searches until it observes cumulative movement of about two pixels across at least two increases. Slow or short bars may take longer. Keep the progress bar visible and move the panel by dragging its header if needed.
4. Tracking swipes after a measured progress peak of at least 82% and two readings at or below 22%, with prior forward movement. Re-detect bar clears the current tracking. Pause stops further swipes.
5. Tap × in the floating panel to stop tracking and hide controls. To bring it back, open Smart Auto Scroller and tap Open floating controls. An already dispatched gesture can finish; closing cancels future gestures. Accessibility remains enabled until you disable it in system settings.
6. App/window or screen-size changes stop tracking. Open the intended app and tap Start again.

## Tests and limits
Pure Java tests passed: 10 loop/measurement checks, moving white/gray and red/gray bars, static and hidden bars, and four new synthetic cases covering a 65-pixel short line, 216/230-pixel long lines, 1/8-pixel thickness, repeated unchanged frames and a transparent track on a uniform background. Android compilation, performance, real video detection and actual device gestures have not been verified here. Hidden or protected bars, extremely short or low-contrast bars, variable backgrounds and nonstandard progress indicators may fail. Screenshots are processed in memory; no internet permission or image saving.
