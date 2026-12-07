# Smart Auto Scroller 3.0 — Android 11+

Manual line selection is completely removed. Start searches for a thin, partly filled horizontal bar whose boundary moves consistently across consecutive screenshots. Test Swipe dispatches an upward gesture to the current application window without any bar detection or calibration. A gesture completion callback confirms Android delivered it, not that the video actually changed.

## Build with GitHub Actions
Extract the ZIP and upload all contents to a clean repository root, including hidden `.github/workflows/build.yml`. The root must contain `settings.gradle`, `build.gradle`, `app/`, `tests/` and `.github/`. Open Actions > Build Android APK > Run workflow if it did not already start. Download `SmartAutoScroller-Android-v3.0-APK` from the successful run's Artifacts, unzip it and install the APK. Uninstall the older app first if debug signatures differ; enable accessibility again. The installed app and floating panel both show 3.0. Alternatively build in Android Studio with JDK 17, SDK 35, Gradle 8.9 and AGP 8.7.3 (no Gradle wrapper provided).

## Use
1. Enable the accessibility service in the app. Android 13+ may require allowing restricted settings in the app info menu for sideloaded builds; grant only if you trust the app.
2. Open a Reel/Short/video in the target app. Tap **Test Swipe** on the floating panel to check an independent upward gesture. No selection screen exists in this version. If Android reports gesture delivery but the app does not advance, adjust swipe duration under Options.
3. Tap **Start (Auto Detect)**. The detector searches for a horizontal line that advances over consecutive screenshots. The live percentage appears once a line is found. Keep the bar visible and move the floating panel away if it covers the bar. Drag the header to move controls.
4. When the detected progress rises to at least 82% then returns to 22% or below on two samples, the app swipes up. It searches again for the next video's bar. No fixed video-duration timer triggers a swipe. Use Pause to stop future swipes; a gesture already dispatched may finish.
5. A change of app/window or screen size stops tracking; open the intended app and tap Start again. Re-detect bar resets the automatic detector. Disable accessibility to remove the overlay.

## Limitations and tests
Screen-only heuristic, not a trained AI detector. Requires a visible, capturable horizontal progress bar with distinguishable filled and empty portions; transparent or hidden bars, bars too short, very fast videos, changing colors and manual seeks may be missed or misidentified. Swipe uses the center of the active app's window. Full-screen videos work best in principle, but actual device compatibility is unverified. No internet permission; screenshots are processed in memory and not saved. 

Pure Java tests passed locally: 10 existing loop/measurement tests, plus synthetic white/gray and red/gray moving bars, loop reset, hidden bar and static bar rejection. Android compilation and real-device gesture/UI behavior have not been tested here. GitHub Actions runs the tests before building.
