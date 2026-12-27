# Release preparation · 0.4.0

The public build uses version code 6 and a dedicated release certificate. Earlier results below refer to development builds.

# AronEyes 0.4.0-dev · development snapshot

## Interface update

Both APK configurations compiled. All 23 JVM tests passed. Lint reported zero errors and 11 warnings. All three packaged APKs match the 0.3.0 signing certificate and contain the expected model files. The UI was not rendered or tested on a device.


Settings offers 65 language choices and four theme preferences. The library has an adaptive document grid, folder picker and sort menu. Add, Text and Export group the main editing workflows. Language catalogs are machine-assisted drafts with manual corrections. No native-speaker or device layout sign-off. Both OCR and interface selection stay offline. Compact is the default build. Use -Pexpanded=true for all OCR models.

## Library and packaging

Library opens on launch with private thumbnail previews, folders, favourites, sorting, title and OCR search, restore and permanent deletion. All edits are saved automatically. Existing draft discovery reads the old private scan directory without moving it.

In 0.3.0, the previous 201.83 MiB universal APK now measures 96.87 MiB universal and 37.11 MiB ARM64. Both use compressed native libraries and DEX. The ARM64 build contains only its matching native code. In 0.3.0 all five generated APKs passed signature checks and matched the previous OCR model and platform-specific native library hashes. Host SQLite exercised the generated Room schema and DAO queries for favourite toggling, rename, folder removal, literal and Bengali search, trash, restoration, invalidation and purge.

## Working code

- Android 10+, CameraX manual capture, tap to focus, torch, zoom and exposure. Experimental live contour overlay and opt-in steady auto capture with a manual fallback.
- Batch photo import, multiple persistent multi-page documents, duplicate, reorder, delete, four-corner correction with a 3× loupe, automatic border reset, pinch and double-tap zoom, 90° rotation, freehand pen and undo.
- Eleven colour and tone presets, three manual controls, comparison and reset. Full-size originals stay in private storage. Draft properties introduced in this version have defaults for older drafts.
- JPEG, PNG, WebP, TXT, PDF and experimental searchable PDF. Ordinary PDFs support one page or all, fixed paper formats, margins, orientation, numbering and quality. Compact uses sampled inputs. PDFs are prepared and checked before opening the save picker. Provider failures can still leave incomplete files.
- Offline Tesseract text recognition for one or all pages with 65 language choices in the expanded build or 11 in compact. Normalized OCR text is indexed locally for search. Searchable output includes an invisible text layer. Check recognition before sharing.

## Verified on the build host

- Debug APK and test APK compiled with Gradle 8.11.1 and JDK 17 using cached dependencies and strict SHA-256 verification. See the 0.4.0 verification notes above. No INTERNET permission.
- Desktop Tesseract loaded all 67 model files (65 choices plus two auxiliary script models) and read a synthetic English heading. Poppler extracted test English and Bengali text from two generated PDF pages. Rendered samples matched the image-only reference.
- No Android device or emulator connected. Six instrumentation tests compiled only. The Android UI, prior-draft discovery and upgrade path remain untested on hardware. No claim of full Lens or Adobe Scan parity, release readiness, security audit or field accuracy.

## Next checks

1. Retest the original empty-PDF report on device, including low storage, picker cancellation, large photos and process recreation. Test compact mode separately. Full-resolution requests can exceed the device memory budget.
2. Measure auto-capture false positives, check preview alignment across aspect ratios, and test rotation, crop loupe, pen placement and physical-device OCR. The overlay assumes a centred crop. Faint edges and motion can confuse detection. Camera controls vary by hardware.
3. Check large text and landscape layouts. Verify native translations, right-to-left gestures, light/dark contrast and large-font layouts on real devices. Verify OCR selection and search on different PDF readers. Some readers ignore ActualText.
4. Validate folder management, Trash, thumbnail performance and OCR search on device. Add tags. Add text annotations, document cleanup, advanced enhancement, security controls and broader export options. No release signing, remote publishing or device benchmarks yet.
