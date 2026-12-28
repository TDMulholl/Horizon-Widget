# Horizon widget
Android home screen widget (Java, no libraries). This is version 1.1, minimum Android 12.
- `app/src`: `Sky` (sun and moon positions), `Weather` (Open-Meteo), `Scene` (all drawing, and the Classic theme), `Synthwave`, `Minimal` and `Pixel` (themes that override its parts; add new ones to `Scene.theme`), `HorizonWidget` (one picture per launcher size), `WeatherJob`, `SetupActivity`.
- `tools/build-apk.sh path/to/android.jar` builds without Gradle. `test/RenderTest.java` runs under Robolectric 4.18.1 with native graphics; it writes pictures that `tools/sheet.py` lays out. `test/T.java` and `tools/astro_check.py` compare the positions with the ephem library.
- Updates must be signed with `signing/horizon.keystore`, which is kept out of this repository. Raise `--version-code` in the build script each time.
