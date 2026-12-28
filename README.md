# Horizon widget
Android home screen widget (Java, no libraries). This is version 1.4.1, minimum Android 12.
- `app/src`: `Sky` (sun and moon positions), `Weather` (Open-Meteo), `Scene` (all drawing, and the Classic theme), `Synthwave`, `Minimal` and `Pixel` (themes that override its parts; add new ones to `Scene.theme`), `HorizonWidget` (one picture per launcher size), `WeatherJob`, `SetupActivity`.
- `tools/build-apk.sh path/to/android.jar` builds without Gradle. `test/RenderTest.java` runs under Robolectric 4.18.1 with native graphics; it writes pictures that `tools/sheet.py` lays out. `test/One.java` runs single tests, so they can go in parallel. `test/T.java` and `tools/astro_check.py` compare the positions with the ephem library.
- `Palette` holds the colours sampled from the two wallpapers, `Cloud` the cloud shapes. `Eggs` holds the Lord of the Rings (cover) and Star Trek (inner) Easter eggs: `pick` chooses which show. Keep them small.
- Forecast marks: `Weather.falling` decides what an hour brings (30% chance or more), `Scene.expected` places it on the path.
- Updates must be signed with `signing/horizon.keystore`, which is kept out of this repository. Raise `--version-code` in the build script each time.
- The app: `SetupActivity` builds the pages; `Pager` (swiping), `Tabs`, `Slider`, `Toggle`, `Flow` and `Ui` (wallpaper colours, cards, chips) are its own small parts, because Google's libraries can't be reached from the build. `Preview` draws the widget off the main thread. Every setting is in `Prefs`. Add an entry to `Notes` with each release (a test checks the newest one).
- Easter egg timing: `Eggs.turns` gives each turn an owner; `Prefs.OFTEN` sets the share of turns that show it. `Eggs.moments` come first.
