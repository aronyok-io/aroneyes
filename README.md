<p align="center"><img src="docs/assets/iris-alternate.png" width="112" alt="Blue iris with an infinity pupil"></p>
<h1 align="center">AronEyes</h1>
<p align="center"><strong>Vision Beyond Limits.</strong></p>
<p align="center"><a href="https://github.com/aronyok-io/aroneyes/releases/latest"><img alt="Latest APK" src="https://img.shields.io/github/v/release/aronyok-io/aroneyes?color=085cca"></a>
<img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-006d85">
<a href="LICENSE"><img alt="MIT licence" src="https://img.shields.io/badge/license-MIT-142e50"></a></p>

AronEyes turns photos of paper into a local, editable scan. No account, ads, analytics or internet permission. The first public version is an early release. Use sample pages while camera behaviour and recovery are being tested.

## Language and appearance

Open the gear in the library. Choose **Interface language** to follow the device or search for a language using its native name, English name or code. Choose system, light, dark or black appearance. Open a scan and choose **Text** to set the printed language independently. The language packs run offline. See [language coverage](docs/LANGUAGES.md).

## Try a scan

1. Choose **New scan** or **Import** one or more images. Tap to focus. Use the zoom slider or tap its label to switch to exposure on supported cameras. **Auto** waits for stable edges and sufficient detail.
2. Drag the corners with **Magnifier** enabled. Swipe along tool rows for additional options. **Auto crop** repeats detection and **Full image** resets the outline.
3. Choose **Preview**. Pinch or double-tap to zoom. Pick a preset or open **Adjust** and tap the setting name to choose brightness, contrast or saturation. Use **Compare**, **Rotate** or **Pen**. Pen marks can be undone and are unsuitable for redaction.
4. Use **Pages** to move, duplicate or delete a page. **Export** offers JPEG, PNG and WebP for the current page. **Save PDF** opens print options. **Compact PDF** reduces resolution for smaller files. Save to Downloads for local storage.
5. Choose **Text**, a language and **This page** or **All pages**. Select text to copy, save TXT or choose **Searchable PDF**. Review the output for errors.
6. Return to **Library**. Your edits are saved automatically. Tap the title in the editor to rename the scan.

## Library

The first launch imports the prior working draft as **Previous scan** when present. This keeps the original page files in place. Existing exported files outside the app are separate.

- Tap **Folders → New folder** to create a folder. Choose it before scanning or importing to file new scans there. Use a scan’s ⋮ menu to rename or move it. **Edit folder** lets you rename it or remove it without deleting its scans.
- Tap ☆ to mark a favourite. Combine **Favourites** with a folder or a search. Open the sort menu to choose last edited, document name or page count.
- Search titles and folder names immediately. Open a document and choose **Text → All pages** to make its printed contents searchable. Page edits clear the affected text index until recognition runs again.
- **Trash** retains scans until restored or permanently deleted. Removing a single page from a multi-page scan is permanent.

## Install on Android 10 or later

1. Download **one APK** and `SHA256SUMS` from [GitHub Releases](https://github.com/aronyok-io/aroneyes/releases/latest). Choose arm64 for modern ARM phones or universal if unsure. Both include 65 interface and OCR choices.
2. Compare the file’s SHA-256 with its entry in the checksum file. On Linux run `sha256sum AronEyes-*.apk`.
3. Open the APK and allow installation from that source if prompted. Turn the permission off afterwards.

**Moving from a development build?** Export and verify important documents before uninstalling it. The public signing key differs. Uninstalling removes your private library, edits and Trash. Exported PDFs preserve the rendered pages only.

## Build on Linux

Install JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and platform-tools. Set ANDROID_HOME to your SDK folder. Open the repository root in Android Studio or run the wrapper. Initial builds download dependencies from Google Maven, Maven Central, JitPack (Tesseract4Android only) and the Gradle plugin portal.

```sh
./gradlew -Pexpanded=true testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-universal-debug.apk
./gradlew connectedDebugAndroidTest
./gradlew assembleRelease
```

Instrumentation requires a connected device or emulator. Release output is unsigned in app/build/outputs/apk/release. See [release signing and backup](docs/SIGNING.md). Omit `-Pexpanded=true` for the compact build with 11 OCR choices.

## Design

Compose and Material 3 display a Room-backed document library and page editor. CameraX captures photos, OpenCV finds a page outline, and Android graphics renders corrections. Originals remain separate from edit instructions. See [architecture](docs/ARCHITECTURE.md), [status](docs/DEVELOPMENT_STATUS.md) and [roadmap](docs/ROADMAP.md).

Read [privacy](PRIVACY.md) and the [threat model](docs/THREAT_MODEL.md) before scanning. [Report security issues privately](SECURITY.md). [Contributions](CONTRIBUTING.md) are welcome under the [MIT licence](LICENSE). See [dependency notices](THIRD_PARTY_NOTICES.md).

## Limitations and next steps

OCR and automated corners need review. Some translations are drafts. A storage provider can leave an incomplete export after an interruption. Verify important PDFs before removing originals. The private library has no separate encryption or biometric lock. Device testing, export recovery and accessibility improvements are [planned](docs/ROADMAP.md).

Created by [Aron](https://github.com/aronyok-io) and contributors.
