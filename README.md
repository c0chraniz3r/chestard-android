# Chestard

**Roll. Drop. Clear. Survive.**

Offline portrait arcade game for Android 8.0 and newer. Package `com.chestard.game`. No accounts, network, ads or purchases. Local data is removed on uninstall.

## Play

Choose Play for Classic. The die selects a column, and gravity does the rest. The bottom row clears when all six slots are filled. Remaining checkers slide down one row. A column marked ! has at least ten checkers. At eleven its rim pulses unless reduced motion is enabled. Twelve ends the game after all clears.

| Mode | Control |
| --- | --- |
| Classic | Tap anywhere to roll a fair die. One checker per roll. |
| Turbo | Wait three seconds between turns at level one. Each additional level shortens the gap by 200 ms down to 650 ms. |
| Lucky | Tap anywhere to roll. Every 12 actual rolls earns a stack. Spend it to place three checkers together in one column with at least three open slots. The stack does not count as a roll. |

Each checker earns 10. A turn clearing n rows adds 100 × n × (n + 1) / 2. Clear ten rows per level. Levels change the rim and starfield. Music increases in tempo at levels two and three. Cosmetics use cumulative rows, with all unlock thresholds visible in Customization. The neon rim, slot outlines and die use layered strokes. High contrast overrides board and checker colors and removes the board and die halos in play.

Classic and Turbo can clear at most one row per turn. Every settled board has at least one empty column. Filling it with one checker leaves that column empty again after a clear. For Double Trouble or Triple Threat, use Lucky and build two or three layers in five columns before stacking in the empty one. Lucky implements this single earned power-up. There are no paid or random rewards.

Statistics includes the six-face chart and achievement conditions. A run counts when started. Dedicated Player counts only losses. Longest run counts rolls. High Scores keeps ten results per mode, including nonzero scores from runs deliberately ended in the pause menu or replaced. Resume continues the one active game.

## Build and install

Open the root containing settings.gradle.kts in Android Studio Ladybug or a newer version compatible with AGP 8.7.3. Use JDK 17 or 21. Install Android SDK Platform 35, Build Tools 34.0.0 and Platform Tools. Configure ANDROID_HOME or use the IDE's local.properties. The included wrapper uses Gradle 8.9. Kotlin and the Compose compiler use 2.0.21. The initial build and Robolectric setup need network access for dependencies.

```sh
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.chestard.game/.MainActivity
```

On Windows use gradlew.bat. To install manually, copy the debug APK to the phone and open it in Files. Allow installation from that source if prompted. The debug certificate is for testing. An existing installation signed by a different key cannot be updated in place.

## Verification

```sh
./gradlew testDebugUnitTest lintDebug
./gradlew connectedDebugAndroidTest
```

The second command requires an unlocked emulator or device. Use a test device with disposable app data. The lifecycle test starts a fresh run. JVM tests exercise dimensions, gravity, deterministic turns, valid dice, illegal moves, timing, saves, scores, stacking, progression, achievements and restoration. Robolectric simulates the activity on API 35. Reports are under app/build/reports.

Before distributing, check API 26 and 35 hardware, small and tall screens, large fonts, TalkBack, gesture and button navigation, audio routing, haptics, process death, and sustained frame times. Target 16.7 ms per frame at 60 Hz. Use Android Studio's System Trace or Android GPU Inspector on actual hardware.

## Release

1. Set versionCode and versionName in app/build.gradle.kts. Confirm the target SDK meets your distribution channel's current requirements.
2. In Android Studio select Build → Generate Signed Bundle / APK. Choose Android App Bundle or APK, module app and the release variant. Create or select an upload keystore outside the project. Back it up securely and keep passwords out of source control.
3. Repeat for the other format. The IDE shows the output location. Test the signed APK on a clean device and as an update using the same certificate. Validate the bundle with bundletool and use an internal testing track before production.

For unsigned artifacts run `./gradlew assembleRelease bundleRelease`. Find them in app/build/outputs/apk/release and app/build/outputs/bundle/release. For manual APK signing use zipalign before apksigner, then run `apksigner verify --verbose signed.apk`. Sign bundles with jarsigner or use the IDE wizard. No release credentials are included.

## Implementation notes

- Engine.kt has no Android dependencies. Board row zero is the floor. Each turn creates a bounded 12 × 6 Boolean array from six saved heights and accepts one start. The injected die function defaults to Kotlin Random.nextInt(1, 7). Rendering never draws from that generator.
- GameViewModel drives phases using frame deltas only during visible play. Pausing retains the current phase. Backgrounding suspends play. Process recreation loads the latest durable snapshot from the menu. Interrupting an animation can discard that unfinished turn. A force kill before an asynchronous disk write completes may roll back to the previous snapshot.
- GameRepository writes one versioned JSON value to Preferences DataStore. A single writer coalesces pending immutable profiles, keeping scores, board and counters together. Profile rejects a second commit of an already applied turn.
- MainActivity and Screens contain the interface. Art handles Canvas graphics. ArcadeAudio uses SoundPool and MediaPlayer. See ASSETS.md for artwork, sound and regeneration details.

## Delivery checks and limitations

The debug APK and Android test APK compiled with OpenJDK 21. The 11 JVM tests passed, including 300 seeded runs and an API 35 Robolectric activity test covering pause, resume and automatic play. The screenshots folder contains native-rendered Robolectric captures at 360 × 740. Android lint reported zero errors and warnings including portrait orientation and newer library versions. The device instrumentation suite was compiled but could not be executed here. No physical-device frame-rate, audio, haptic or screen-reader measurements have been made. The delivered APK uses a debug signing certificate. Release signing and store upload are separate steps.
