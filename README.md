# Pool Guideline (Android prototype)

Draws a geometric shot suggestion over a pool game by reading the screen.

## Get an APK (no Android Studio needed)
1. Create a free GitHub account and a new empty repository.
2. Upload the contents of this folder (including the `.github` folder) to it.
3. Open the **Actions** tab, pick **Build debug APK**, tap **Run workflow**.
4. When it finishes (about 5 minutes), open the run and download the
   `PoolGuideline-debug-apk` artifact. Unzip it to get `app-debug.apk`.

## Or build in Android Studio
1. Open this folder, let Gradle sync (install Android SDK 35 if asked).
2. Build > Build Bundle(s) / APK(s) > Build APK(s).

## Run
1. Install the APK (allow "install unknown apps" for your browser or file manager).
2. Open Pool Guideline, grant "Display over other apps".
3. Tap Start and approve the screen-capture prompt.
4. Switch to the game. Stop from the app or the notification.

## Limitations
- Not device-tested. Expect to tune the detector.
- Felt is found by color (blue/green); balls by Hough circles. Ads, overlays and
  unusual table colors can confuse it. The cue-ball heuristic is rough.
- Planner is idealized geometry only: no spin, speed, cushions or physics.
- Some games block screen capture.
- It does not control the game or send input. Use only where the game's rules allow it.
