# FastQr

Turn anything into a QR code in one tap: from your clipboard with the Quick Settings tile, from any app with the
share sheet, or from text you select.

<p>
<img src="docs/screenshots/popup.png" width="24%" alt="A QR code on a card over another app">
<img src="docs/screenshots/create.png" width="24%" alt="Creating a Wi-Fi code">
<img src="docs/screenshots/style.png" width="24%" alt="Choosing a style">
<img src="docs/screenshots/settings.png" width="24%" alt="Settings">
</p>

## Features

- **Fast**: Quick Settings tile, share sheet, text selection menu and launcher shortcuts
- **Any kind of code**: text, links, Wi-Fi, contacts, email, phone numbers, messages, locations and events
- **Your style**: 8 patterns, 5 corner frames, 5 corner centers, gradients, palettes, custom colors and a logo.
  Save the looks you like, or let *Surprise me* find one.
- **Always scannable**: every change is read back on the spot, and you are told if it will not scan well
- **Save and share** as PNG or SVG, with an optional transparent background
- **Read codes** from a picture, in the app or by sharing the picture to it
- **History** with search and pins, kept only on your device. Text marked as sensitive is never stored.
- **Material 3 Expressive**, with dynamic color, dark and pure black themes, and layouts for tablets and foldables

FastQr asks for no permissions and never connects to the internet. It needs Android 8.0 or newer.

## Building

Open the project in a current Android Studio, or run:

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest               # includes reading back every style
./gradlew testDebugUnitTest -Pscreenshots # also refreshes docs/screenshots
```

Letters are set in [Google Sans Flex](https://github.com/googlefonts/googlesans-flex), under the
[SIL Open Font License](app/src/main/assets/licenses/GoogleSansFlex-OFL.txt).
