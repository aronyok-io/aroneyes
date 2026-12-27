# Local data

Camera access is requested only for scanning. Import and export use the Android document picker. A provider you choose can independently sync data to the cloud. AronEyes requests no internet access and has no telemetry.

Documents including original metadata stay in app-private no-backup storage. Room stores titles, folder membership, favourites and normalized recognized text on the device. This database is excluded from app backup. Trash retains scans and their search text until permanently deleted. Thumbnails are generated in memory. The library is not a separately encrypted vault. JPEG and PDF exports are rendered from pixels without copying original EXIF. Exports are outside app control and survive clearing the draft. File deletion cannot guarantee physical erasure.

Text recognition runs locally. Copied text can be visible to the system clipboard. Searchable PDFs include machine-readable words even where a viewer shows only the image. Pen strokes are reversible annotations and must never be relied on for redaction. No biometric lock or vault is included.
