# Wallbrew

Minimalist wallpaper generator for Android and the web. Pick any colours or leave them random, choose a style, and get as many different wallpapers as you like.

**[Open the web version](https://chirpy7775.github.io/Wallbrew/)** · **[Download the Android app](https://github.com/chirpy7775/Wallbrew/releases/latest)**

![Web version](docs/web.jpg)

## Features

- 25 styles: solid colour, 7 gradients, 12 patterns and 5 three-dimensional ones: folds of cloth, dunes, a glowing curve, the same curve with orbs, and a wave with an edge that is crisp in places and soft in others.
- Any colour, not just presets: up to six per wallpaper, with a full picker and hex input. Add one to a wallpaper you are looking at, and a solid colour turns into a gradient.
- Smooth gradients without banding: colours are mixed in OKLab and dithered.
- Preferences for new wallpapers: dark (good for AMOLED screens), smooth colours in patterns, symmetric linear gradients.
- Adjustable scale, rotation, contrast, darkness, grain and a darker top edge for the status bar.
- Drag any gradient or pattern to move it, pinch or scroll to zoom, twist to turn.
- Every wallpaper has a short code such as `C000-4K7`. Enter it in the app or on the site to get the same wallpaper again. Saved files have the code in their name.
- Everything is drawn on your device. No accounts, no ads, no network requests while generating.
- English interface, with Russian used when the system or browser language is Russian.

![All styles](docs/styles.jpg)

## Web version

Made for desktop wallpapers: 4K, 5K, 8K, 16K, ultrawide, phone or any custom size up to 16384×16384, saved as PNG or JPEG. The address of an open wallpaper contains its full recipe, so a link is enough to share it.

Needs a browser with WebGL 2: Chrome or Edge 80+, Firefox 113+, Safari 16.4+.

To run it locally, open `web/index.html`. There is nothing to install or build, and the `web/` folder can be put on any static hosting.

## Android app

Sets the wallpaper on the home screen, the lock screen or both, at the exact size of the display. It can also save the image to the gallery, and it keeps favourites and history. Needs Android 10 or later; the only permission is setting the wallpaper.

![Android app](docs/android.jpg)

### Building

You need JDK 17 and Android SDK 35. Set `JAVA_HOME`, and point to the SDK with `ANDROID_HOME` or `sdk.dir` in `local.properties`.

```sh
./gradlew :app:assembleRelease
```

The APK appears in `app/build/outputs/apk/release/`. Without a release key it is signed with your local debug key, so it cannot update the published version. To use your own key (alias `wallgen`), set `wallgen.keystore` and `wallgen.keystore.password` in `local.properties`.

### Checking that both versions agree

The rules of a wallpaper (codes, palettes, colours) are written twice, in Kotlin and in JavaScript. One test runs both on thousands of random wallpapers and compares the results:

```sh
./gradlew :app:testDebugUnitTest
```

It also runs before every release build and on GitHub after a push.

## How it works

There are no stored images. Every wallpaper is computed by a GLSL shader from a small recipe: style, colours, a random seed and adjustments. The same recipe always gives the same picture.

| Path | Contents |
| --- | --- |
| `shared/shaders/` | Shaders used by both versions: one file per style, plus `common.glsl` and `main.glsl` |
| `app/` | Android app, Kotlin and OpenGL ES 3 |
| `web/` | Web version, plain JavaScript and WebGL 2 |
| `tools/bundle_shaders.py` | Packs the shaders into `web/shaders.js`; run it after changing a shader |

The project used to be called WallGen, so the application id is still `dev.wallgen`.

### Adding a style

1. Create `shared/shaders/<name>.glsl` with a `vec3 style(vec2 p)` function that returns an OKLab colour.
2. Android: add it to the end of the list in `Style.kt`, because codes hold its place there, and its title to `strings.xml`.
3. Web: add the name to `core.js` in the same place and its title to `app.js`, then run `python3 tools/bundle_shaders.py`.

The debug build can draw a contact sheet, one row per style and one column per seed, to check a style quickly:

```sh
adb shell "am broadcast -n dev.wallgen.debug/dev.wallgen.SheetReceiver --es filter patterns --es colors '#1F2C3B' --ei cols 10 --ei seed 1"
adb pull /sdcard/Android/data/dev.wallgen.debug/files/sheet.png
```

## License

Wallbrew is under the [GNU General Public License v3.0](LICENSE).
