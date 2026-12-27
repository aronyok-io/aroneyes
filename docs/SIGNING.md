# Release signing

Only the maintainer needs the original release key. Contributors can run debug builds or create unsigned release builds without credentials. Never send anyone a keystore or password.

Use a trusted local checkout, JDK 17 and a private directory outside Git (mode 700). Keep the PKCS12 file at mode 600. The alias is `aroneyes`. The store and private key share a password. In Bash, run this from the repository root with shell tracing disabled. Credentials are scoped to a subshell and the password is read without echo.

```bash
(
  set -eu
  set +x
  umask 077
  read -r -p "Absolute keystore path > " ARONEYES_KEYSTORE
  IFS= read -rs -p "Release password > " ARONEYES_PASSWORD
  echo
  export ARONEYES_KEYSTORE ARONEYES_PASSWORD
  keytool -list -alias aroneyes -keystore "$ARONEYES_KEYSTORE" -storepass:env ARONEYES_PASSWORD
  ./gradlew --no-daemon --no-configuration-cache --offline --dependency-verification strict \
    -Pexpanded=true -PsignRelease=true testReleaseUnitTest lintRelease assembleRelease
)
```

Populate the dependency cache first with an unsigned build. Do not use build scans, debug logging or untrusted build scripts when signing. Verify every APK with `apksigner verify --verbose --print-certs`. Compare its signer SHA-256 with the first verified release and verify its version code increases. Generate checksums after signing with `sha256sum *.apk > SHA256SUMS` inside a clean release directory.

## Encrypted offline backup

1. Save the original password in a password manager. Connect a trusted removable drive. Set `KEY` to the absolute keystore path and `DRIVE` to the mounted drive directory.
2. Run `gpg --no-symkey-cache --symmetric --cipher-algo AES256 --output "$DRIVE/aroneyes.p12.gpg" "$KEY"`. Enter a different strong passphrase in GnuPG’s private prompt. Store it separately from the drive.
3. Verify the backup using `(set -o pipefail && gpg --no-symkey-cache --decrypt "$DRIVE/aroneyes.p12.gpg" | cmp - "$KEY")`. Check for exit code zero. Repeat on a second drive and keep the two offline in separate secure locations.
4. To recover, decrypt into a new private directory with umask 077. Run `keytool -list -v -keystore release.p12 -alias aroneyes` and compare the certificate fingerprint before signing. Never overwrite the working key during a restore test.

Keep the same key for all updates. Losing it or its password can prevent updates to installed copies.

The v0.4.0 certificate SHA-256 is `625600edffed0a2213d7bf0fdd3a9abd26e6dc0168b30776ebd3d19e079c5914`.
