GROWTH 365 — Android app with a persistent native focus-timer notification

WHAT IS INCLUDED
- The GROWTH 365 v4 resilient timer tracker is bundled inside the Android app.
- The Android app opens the bundled tracker locally; it does not need a Netlify URL or a separate v5 website upload.
- Start, Pause/Resume and Finish send timer state to an Android foreground service.
- While a session is running, Android displays an ongoing notification with a system chronometer outside the app.
- A draggable floating timer bubble can stay on top of other apps after the user grants Android "Display over other apps" permission.
- The floating bubble updates every second, can be dragged around the screen, and tapping it opens GROWTH 365.
- Backup export/import remains available in the tracker.

BUILD ON GITHUB (NO COMPUTER REQUIRED AFTER UPLOAD)
1. Extract this ZIP on your phone.
2. In your GitHub repository, upload the CONTENTS of the extracted folder to the repository root (not the ZIP file). Keep the .github/workflows/build-apk.yml file and its folders.
3. Commit the uploaded files to the main branch.
4. Open the repository's Actions tab. Select "Build GROWTH 365 APK" and wait for the run to complete successfully.
5. Open the completed workflow run, scroll to Artifacts, and download GROWTH-365-APK.
6. Extract the downloaded artifact ZIP and install app-debug.apk on your Android phone.
7. Allow notifications when prompted. When you start the timer, Android will ask you to enable "Display over other apps" for GROWTH 365; turn it ON and return to the app.
8. In Android settings, allow background/unrestricted battery use for GROWTH 365 if available.

IMPORTANT DATA NOTE
The Android app and your existing Chrome/Netlify website use separate storage. Before switching, open your existing GROWTH 365 website, use Backup to export your records, then install the APK and use Restore to import the JSON backup. Keep your old website and backup until you confirm everything is present in the Android app.

NOTIFICATION BEHAVIOR
The system notification appears after you start a focus session inside the Android app. Pausing updates it to a paused notification; finishing removes it. The floating timer appears only after "Display over other apps" permission is granted. It remains visible over other apps while the session is active or paused, and disappears when the session is finished. Android battery management and notification/overlay permissions can affect background behavior.
