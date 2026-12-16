# Chestard asset provenance

All artwork and audio in the app were created for this project. The original checker, board, die, menus, particle effects, music, sound effects, splash and icon may be used, modified and redistributed with Chestard and derivative projects, including commercially, without attribution. No stock assets, recordings, game rips or downloaded fonts are included.

- Art.kt and MainActivity.kt draw the game with Compose primitives and system typefaces.
- res/drawable/mark.xml contains the vector icon shared by the launcher and splash.
- tools/synth.py generates every file in app/src/main/res/raw with Python's standard library. From the project root, run `python3 tools/synth.py` to reproduce them. The three pulse tracks share an original melody. The ten effects cover taps, roll, fall, landing, row, combo, level, achievement, loss and record.
- Platform fonts remain on Android. The Gradle wrapper, Kotlin, AndroidX, Gson, JUnit and Robolectric retain their own upstream licenses. The test frameworks are development dependencies only.
