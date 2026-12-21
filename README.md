# OSkeys • Glass Edition

An original monochrome Android IME supporting Android 6+ and 32/64-bit devices.

## What's new in 1.1.0
- Pure black or white backgrounds, no colored gradients. Independent keyboard and key opacity sliders.
- Frosted, Liquid and Hybrid options: flat or outlined translucent keys, with optional monochrome water-ripple backdrop on Liquid/Hybrid. Hemat, Normal and Beta control animations and effects.
- Original SVG emoji icon rendered as Android VectorDrawable; vector shift, backspace, enter, globe and settings.
- Full customization: height, font size, corner radius, key spacing, number row, toolbar, water intensity, animated key preview, sound, haptic feedback, repeat-delete delay, language, suggestions, autocorrect, capitalization and reset.
- Native InputMethodService, registration status, enable and choose-IME buttons, and a system text-field test.
- Local Indonesian/English starter lexicon, emojis, symbols and privacy mode for sensitive inputs. No internet, microphone or storage permission. No typed history.
- Full settings preview. Appearance and opacity depend on Android's IME compositor; do not expect real backdrop refraction behind other apps. Water is a drawn ripple effect, not an iOS system shader.

## Install
1. Download the latest APK from [Releases](https://github.com/fareezcen/OSkeys-/releases/latest).
2. If the existing OSkeys uses a different signing certificate, uninstall it first (settings are reset).
3. Open OSkeys; press **Aktifkan**, allow OSkeys in system keyboard settings, then return.
4. Press **Pilih keyboard** and choose OSkeys, then use **Uji keyboard sistem**.
5. Customize the keyboard and test the preview.

## Build
JDK 17, Gradle 8.9 and Android SDK 35:
```sh
bash tests/test-lexicon.sh
gradle :app:assembleDebug
```

CI checks the local dictionary, compiles and lints, verifies the APK signature/checksum, then installs the signed APK on an Android 10 emulator and checks registration, setting, and visible IME. Only a successful run publishes the latest release.

For stable upgrade signing, configure repository Actions secrets OSKEYS_KEYSTORE_BASE64, OSKEYS_STORE_PASSWORD, OSKEYS_KEY_ALIAS, and OSKEYS_KEY_PASSWORD. Without them, CI creates a new signing key for each preview build; reinstall may be necessary. Never commit a private signing key.

OSkeys is independent and not associated with Apple.
