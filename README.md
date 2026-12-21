# ◈ OSkeys
**An original glass keyboard for Android.** Lightweight native IME, no account or network access.

## Features
- Frosted: softly diffused backdrop; Liquid: layered specular highlights; Hybrid: both.
- Three independent performance profiles: **Hemat** (static colors, no bounce/popups), **Normal** (glass and spring key animation), **Beta** (experimental moving glass highlight).
- Theme (system / dark / light), height (75–135%), background brightness, optional bubble preview and haptic feedback.
- QWERTY, number and symbol pages, emoji, shift, double-tap caps lock, long-press backspace, contextual enter actions and IME switcher.
- Indonesian and English offline word suggestions and optional conservative dictionary autocorrect. The starter lexicon is intentionally small.
- In-app interactive preview and setup status. No Internet permission or keyboard history storage; suggestions and popups are disabled in password fields.
- Android 6+ (API 23), universal APK (Java only).

The visual style is independently designed. Glass effects are simulated using lightweight native gradients and highlights; they do not sample or blur other apps' underlying content.

## Install
1. Open [Releases](https://github.com/fareezcen/OSkeys-/releases/latest) and download the APK.
2. Allow installation from your browser if Android asks.
3. Launch OSkeys and tap **Aktifkan OSkeys**. Enable it in Android's input method settings.
4. Return and tap **Jadikan keyboard aktif**. Select OSkeys.
5. Customize the appearance and test typing.

Android displays a standard keyboard privacy warning. OSkeys has no runtime network, microphone, contact or storage permissions. Never install a keyboard APK from an untrusted source.

## Build
Use JDK 17, Gradle 8.9, Android SDK 35 and Android build tools 35.0.0.
```sh
bash tests/test-lexicon.sh
gradle :app:assembleDebug
```
CI tests the lexicon, builds and lints the release, verifies its APK signature, generates SHA-256 checksums, and publishes v1.0.0 as latest once successful.

For stable future releases, configure repository Actions secrets OSKEYS_KEYSTORE_BASE64, OSKEYS_STORE_PASSWORD, OSKEYS_KEY_ALIAS, and OSKEYS_KEY_PASSWORD with a privately backed-up signing key before building. If absent, CI makes a one-time preview signing identity. Android will require uninstall/reinstall when a future APK is signed with a different certificate; never commit a signing key.

### Known limitations
- A small starter offline lexicon; no cloud AI, swipe typing, or speech recognition.
- Glass is simulated even on Android 10, not a live backdrop blur from another app.
- Actual latency, thermal behavior and compatibility must be verified on physical devices.
- OSkeys is independent and not associated with Apple.
