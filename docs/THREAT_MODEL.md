# Threat model

Protect originals, edits and exports from other ordinary apps, accidental sharing and malformed input. Only the launcher accepts external starts. It ignores inbound data. Camera access is optional. FLAG_SECURE limits screen capture and task previews. No app backup, shared working directory, arbitrary paths, embedded browser or network permission is required.

Treat picker providers as untrusted. Accept content URIs, cap copies at 64 MiB, reject animated images and dimensions above 16,000 per side or 64 megapixels. Native decoding and OpenCV still depend on patched runtimes. A blocked provider, very complex contour image or long PDF can exhaust resources. Cancellation occurs between pages and may leave incomplete files.

A compromised OS, unlocked device, malicious input provider, shoulder surfing or cloud-backed export destination can expose data. Private storage provides OS isolation only. No independent audit has occurred. Use synthetic fixtures during testing.
