# Dependency notices

- AndroidX including CameraX, Compose, Material 3, Lifecycle and Test — Android Open Source Project, Apache 2.0.
- Kotlin and kotlinx.coroutines — JetBrains and contributors, Apache 2.0.
- OpenCV 4.11.0 — OpenCV contributors, Apache 2.0. Native binaries include independently licensed components.
- Gradle wrapper and Android Gradle Plugin — Apache 2.0.
- JUnit 4.13.2 — Eclipse Public License 1.0, tests only.

See [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0), [EPL 1.0](https://www.eclipse.org/legal/epl-v10.html) and [OpenCV third-party sources](https://github.com/opencv/opencv/tree/4.11.0/3rdparty). Preserve packaged notices. See [native component notices](docs/licenses) and the [Apache licence](docs/Apache-2.0.txt). This software is based in part on the work of the Independent JPEG Group.

[Tesseract4Android 4.9.0](https://github.com/adaptech-cz/Tesseract4Android/tree/4.9.0), [Tesseract](https://github.com/tesseract-ocr/tesseract) and [tessdata_fast 4.1.0](https://github.com/tesseract-ocr/tessdata_fast/tree/4.1.0) use Apache 2.0. The Android library includes Leptonica and JPEG/PNG libraries with their own notices. Model digests are recorded in docs/MODELS.sha256. The models are copied from the upstream release without modification.
AndroidX Room 2.7.1 and Kotlin Symbol Processing 2.1.20-1.0.32 use the Apache 2.0 licence. The library database stays on the device.

The expanded edition includes tessdata_fast 4.1.0 model files for the languages in docs/LANGUAGES.md, including auxiliary Cyrillic models for Azerbaijani and Uzbek. See docs/MODELS.sha256 for checksums. Translation drafts used [NLLB-200 distilled 600M](https://huggingface.co/facebook/nllb-200-distilled-600M) offline during development. No translation engine or translation model ships in the APK.
