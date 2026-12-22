# WallGen

Генератор минималистичных обоев. Две версии с общими шейдерами:

- **Android 10+** (`app/`). Работает офлайн, единственное разрешение — установка обоев.
- **Веб** (`web/`) для ПК и всего остального: 4K, 5K, 8K, 16K и любой свой размер до 16384×16384. Работает целиком в браузере, без сервера и внешних запросов.

## Веб-версия

**https://chirpy7775.github.io/WallGen/**

Локально: открыть `web/index.html` двойным кликом или выложить папку `web/` на любой статический хостинг. Нужен браузер с WebGL 2: Chrome или Edge 80+, Firefox 113+, Safari 16.4+.

Сайт на GitHub Pages обновляет `.github/workflows/pages.yml` при каждом изменении в `web/`, `shared/` или `tools/`.

После правки шейдеров локально запустить `python3 tools/bundle_shaders.py`: он собирает их в `web/shaders.js`.

- `core.js` — цвета, палитры, рецепты (те же алгоритмы, что в Android-версии).
- `engine.js` — рендер плитками и потоковая запись PNG.
- `app.js` — интерфейс, русский и английский.

## Сборка Android-версии

Нужны JDK 17 (`JAVA_HOME`) и Android SDK 35 (`sdk.dir` в `local.properties`).

```sh
./gradlew :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk
```

Релиз подписан локальным debug-ключом: для себя достаточно, для публикации нужен свой.

## Устройство

- `shared/shaders/` — рисунки, общие с веб-версией. `common.glsl` (цвет, шум, цветовое поле), файл стиля с функцией `style(p)`, `main.glsl` (сглаживание, тень, дизеринг).
- `Recipe.kt` — рецепт обоев: стиль, цвета, seed, настройки. Один рецепт всегда даёт одну и ту же картинку.
- `Renderer.kt` — рендер на GPU вне экрана; миниатюры, превью и сами обои рисует один и тот же код.
- `Wallpapers.kt` — установка и сохранение в PNG.
- `ui/` — экраны.

Новый стиль: добавить `<имя>.glsl`; для Android — строку в `Style.kt` и название в `strings.xml`; для веба — имя в `core.js`, название в `app.js` и пересобрать `shaders.js`.

## Контактный лист (debug-сборка)

```sh
adb shell "am broadcast -n dev.wallgen.debug/dev.wallgen.SheetReceiver --es filter patterns --es colors '#1F2C3B' --ei cols 10 --ei seed 1"
adb pull /sdcard/Android/data/dev.wallgen.debug/files/sheet.png
```
