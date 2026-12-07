# Smart Auto Scroller 2.1 — visual refresh

The main screen and floating panel are both dark and marked 2.1. The ZIP contains the project at its root. Upload the extracted contents, including `.github`, to a clean repository root. The Actions artifact is `SmartAutoScroller-Android-v2.1-APK`. Application ID is unchanged; uninstall older debug APKs if signing keys differ, then re-enable Accessibility for 2.1.

# Smart Auto Scroller v2 — Android 11+

## Build on GitHub
Extract the ZIP. In the existing repo replace the old project files with the new files, keeping the same project location (repository root, or SmartAutoScroller/). Put `.github/workflows/build.yml` at the REPOSITORY ROOT, even if the app is nested. Replace the old workflow, do not create a duplicate. Commit, open Actions > Build Android APK, and download the artifact after a successful run. Alternatively use Android Studio with JDK 17, SDK 35, Gradle 8.9 and AGP 8.7.3. No wrapper included. Package ID unchanged. GitHub runners may generate different debug signing keys; if Android refuses the update, uninstall v1 before installing v2 (settings are reset).

## Use
1. Install APK and enable the Smart Auto Scroller accessibility service. On some Android 13+ devices sideloaded apps require App info > menu > Allow restricted settings; only grant if you trust this app.
2. Open a video app. Tap Set line on the floating control and drag along the entire horizontal progress line while it is 20–80% filled. The selection is nearly transparent; drag indicator and instructions are shown. Tap near the instructions to cancel, or wait for the selection timeout.
3. Tap Test swipe. The overlay hides, an upward gesture is dispatched inside the selected app window, and completion or failure is shown. The OS reporting delivery does not guarantee the app advanced. If needed try changing swipe duration under Options.
4. Tap Start, move the panel away from the progress line using its header. Live percentage is shown. After observed increasing progress reaching at least 82%, followed by two readings at 22% or below, the app swipes upward. The swipe count is the number of Android-confirmed completed gestures, including tests. Pause stops future tracking; a dispatched gesture may finish.
5. Switching windows/apps or rotating requires selecting the line again. If the bar disappears or looks different the detector resets and may require recalibration. Color tolerance can be adjusted.

Manual calibration only. Not all apps expose an accessible or capturable progress bar. Hidden/transparent/gradient bars, similar background colors, quick loops and manual seeks may cause misses or false positives. No automatic visual AI detection. Swipe uses the middle of the selected application window; layouts with a small player may not respond. No network permission; screen captures are processed locally in memory and not saved. Disable Accessibility to remove the overlay.

Test status: pure Java detector tests run locally; Android code and real device gestures have not been built/tested in this environment.
