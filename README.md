<p align="center">
  <img src="docs/banner.png" alt="NNOK Magic 8-Ball" width="100%">
</p>

<h1 align="center">NNOK Magic 8-Ball</h1>

<p align="center">
  <b>Ask a yes-or-no question. Shake or tap for the answer.</b><br>
  A simple, offline Magic 8-Ball for Android, in <b>English</b> and <b>বাংলা</b>.
</p>

<p align="center">
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Offline" src="https://img.shields.io/badge/internet-not%20required-000000">
  <img alt="Permissions" src="https://img.shields.io/badge/permissions-none-EC6D02">
  <img alt="Languages" src="https://img.shields.io/badge/languages-English%20%7C%20Bengali-1E88E5">
</p>

---

## How it works

1. Think of a question that can be answered with yes or no.
2. **Shake your phone** or **tap the ball**.
3. The ball shakes, the white "8" gives way to the dark answer window, and an orange
   triangle with the answer fades in: *It is certain*, *Ask again later*, *Don't count on it*…
4. Shake or tap again for another question.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01_home_en.png" width="230"><br><sub>Ready</sub></td>
    <td align="center"><img src="docs/screenshots/02_thinking_en.png" width="230"><br><sub>Shaking: the ball is thinking</sub></td>
    <td align="center"><img src="docs/screenshots/03_reveal_en.png" width="230"><br><sub>The answer fades in</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/04_certain_en.png" width="230"><br><sub>A yes</sub></td>
    <td align="center"><img src="docs/screenshots/05_concentrate_en.png" width="230"><br><sub>A maybe</sub></td>
    <td align="center"><img src="docs/screenshots/06_no_en.png" width="230"><br><sub>A no</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/07_language_en.png" width="230"><br><sub>Language switch</sub></td>
    <td align="center"><img src="docs/screenshots/08_home_bn.png" width="230"><br><sub>বাংলা: ready</sub></td>
    <td align="center"><img src="docs/screenshots/09_answer_bn.png" width="230"><br><sub>বাংলা: answer</sub></td>
  </tr>
</table>

## Features

- 📳 **Shake or tap:** shaking is detected with the accelerometer, which needs no permission.
  On a phone without one, the hint simply says to tap.
- 🎱 **The 20 classic answers:** 10 yes, 5 maybe, 5 no. The same answer never comes twice in a row.
- 🎨 **NNOK look:** black background, the logo's orange with a red outline, a glossy black ball.
- 👋 **Haptics:** ticks while the ball shakes and a firm buzz when the answer appears
  (via `performHapticFeedback`, so no `VIBRATE` permission).
- 🌐 **Two languages:** English and Bengali. The app follows the phone's language, or switch any time
  from ⋮ → Language. The answer on screen is translated too.
- 🪶 **Light:** one custom Canvas view; shaders are built once, so drawing allocates nothing.
  Runs smoothly on low-end phones.
- 📴 **100% offline:** no internet, no ads, no tracking.
- 🔒 **No permissions:** the CI build fails if the debug or release APK ever declares or requests one.

## Download

Every push to `main` builds the APKs with GitHub Actions. Open the latest
**Build APK** run under the *Actions* tab and download the `nnok-magic-8-ball-debug-apk` artifact.

## Build it yourself

**Android Studio:** open this folder, let Gradle sync, then press Run.

**Command line** (JDK 17, Android SDK, Gradle 8.9):

```bash
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Refreshing the screenshots and banner

An emulator cannot be shaken, so the script taps the ball. Answers are random, so most answer shots
start **debug** builds with a `demo_answer` extra (`app/src/debug/.../DemoHook.kt`). Release builds use an
empty stub from `app/src/release/`, so the hook never ships.

1. Run the **Screenshots** workflow from the *Actions* tab and download its `screenshots` artifact.
2. The real tap is slowed down 8× and captured as `burst_*.png`; pick a shaking frame and a fade-in frame
   by eye as `02_thinking_en.png` and `03_reveal_en.png`, and copy the rest into `docs/screenshots/`.
3. Rebuild the banner with `python scripts/make-banner.py` (needs Pillow).
4. If the logo changes, replace `docs/logo-source.png` and run `python scripts/prepare-logo.py`.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/src/main/java/.../EightBallView.kt` | Canvas ball: shake animation, answer window, text fitting, haptics |
| `app/src/main/java/.../ShakeDetector.kt` | Accelerometer shake detection |
| `app/src/main/java/.../MainActivity.kt` | Hint text, sensor lifecycle, language menu |
| `app/src/debug/java/.../DemoHook.kt` | Debug-only fixed answer for screenshots |
| `app/src/main/res/values/strings.xml` | English text and answers |
| `app/src/main/res/values-bn/strings.xml` | Bengali text and answers |
| `scripts/take-screenshots.sh` | Emulator script used by the Screenshots workflow |
| `scripts/make-banner.py` | Builds `docs/banner.png` |

Built with Kotlin, AndroidX AppCompat and Material 3. minSdk 26, targetSdk 34.
