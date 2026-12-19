# Pushing Equilux to GitHub and publishing an APK release

## 1. Prepare and push the repository

Secrets are gitignored: `.env`, `server/.env`, `keystore.properties`, `*.jks`, `*.keystore`, `local.properties`, `.admin-credentials`, `.commandcode/`, build outputs and APKs. Never force-add them.

```bash
cd /home/schizo/Study/equilux
git status
git add .
git commit -m "feat: complete Equilux app phases and release build"
gh repo create equilux --private --source=. --remote=origin --push
# or if the repo already exists:
git remote add origin git@github.com:<you>/equilux.git
git push -u origin main
```

Check `git status --short` is clean and `git log` contains no secrets before pushing. Rotate any secret that may ever have been committed.

## 2. Build a release APK locally

```bash
./gradlew :app:assembleRelease --console=plain
ls -lh app/build/outputs/apk/release/app-release.apk
```

For a production-signed APK, create a local keystore and a gitignored `keystore.properties` with `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Without it the build falls back to the local debug key for tester sideloads. Verify the package with:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## 3. Put the APK in GitHub Releases

### Option A: GitHub website (easiest)

1. Open the repo on GitHub.
2. Right sidebar → Releases → Draft a new release.
3. Click “Choose a tag” → type `v0.1.0` → Create new tag.
4. Title: `Equilux v0.1.0`. Paste release notes.
5. Drag `app-release.apk` into the “Attach binaries” box and rename it to `equilux-v0.1.0.apk`.
6. Click “Publish release”.
7. The public download link is `https://github.com/<user>/<repo>/releases/download/v0.1.0/equilux-v0.1.0.apk`.

### Option B: GitHub CLI

```bash
gh release create v0.1.0 \
  app/build/outputs/apk/release/app-release.apk#equilux-v0.1.0.apk \
  --title "Equilux v0.1.0" \
  --notes "Equilux Android release. Move. Fuel. Rest."
```

### Option C: automatic on tag push

`.github/workflows/android-release.yml` builds the APKs on every push and automatically attaches `equilux-vX.apk` when a `v*` tag is pushed:

```bash
git tag v0.1.0
git push origin main --tags
```

Note: CI builds without your private keystore use the debug fallback signer. For production signing, add keystore secrets in GitHub Actions and decode them into `keystore.properties` in a workflow step; never commit the keystore.

## 4. Installing a release on a phone

Copy or download the APK on the phone, open it and allow “Install unknown apps” for that browser/file manager once. Or with USB debugging:

```bash
adb install -r equilux-v0.1.0.apk
```

If an older tester build is installed, uninstall it first when the signing key changes: `adb uninstall com.equilux.app`.

## Automatic CI releases

Every push to `master`/`main` (and any `v*` tag) runs `.github/workflows/android-release.yml`:

1. Builds debug and release APKs on GitHub Actions.
2. Uploads the workflow artifact `equilux-apk`.
3. Creates or updates the GitHub Release for the version in `app/build.gradle.kts` (`v<versionName>`).
4. Attaches `equilux-v<version>.apk` and `update.json` (versionCode, versionName, APK URL, SHA-256, size, changelog).

### Where the changelog goes

Add `docs/releases/vX.Y.Z.md` before pushing. That file becomes the GitHub Release notes and the `changelog` inside `update.json` and the in-app update dialog.

### Pushing an app update (OTA)

1. Bump `versionCode` (must increase) and `versionName` in `app/build.gradle.kts`.
2. Write `docs/releases/vX.Y.Z.md`.
3. Commit and push to `master` (or push a `vX.Y.Z` tag).
4. CI publishes the new release and `update.json`; the PocketBase `/api/equilux/update` hook reads the latest release manifest automatically. The app checks it on launch and Settings -> Software update.

If GitHub is unreachable from the server, the hook falls back to the `APP_UPDATE_*` variables in `server/.env`.

### Required signing secrets

CI refuses to publish an unsigned/ephemeral-signed APK. Configure repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Register the same keystore SHA-1 in Google Cloud for the Android OAuth client `com.equilux.app` (see `docs/auth-google.md` section 6) so Google Sign-In and OTA updates work on every release.

## CI mirror pipeline (current)

`.github/workflows/android-release.yml` never publishes an ephemeral-signed APK and never fails just because a signing secret is missing. On every push it builds debug+release verification APKs, reads `https://equilux.suhesh.com.np/api/equilux/update`, and if the manifest matches the app version it downloads the stable-signed Oracle APK, verifies size, SHA-256 and signer SHA-1 `FE:1F:FB:67:B4:17:52:9C:D9:DB:66:DC:BF:62:24:21:B7:7E:EC:66`, then creates/updates GitHub Release `v<versionName>` with `equilux-v<versionName>.apk` and `update.json`. If the Oracle manifest is not yet updated, the release step skips cleanly (success) until it is. Changelog source: `docs/releases/vX.Y.Z.md`.

### Staged signed APK (current CI source)
Cloudflare blocks GitHub Actions runner IPs on the public Oracle URL, so CI does not call it. Copy the locally signed release APK to `release-apk/equilux-v<versionName>.apk` before pushing. The workflow verifies its signer SHA-1 (`FE:1F:FB:67:B4:17:52:9C:D9:DB:66:DC:BF:62:24:21:B7:7E:EC:66`), then creates/updates GitHub Release `v<versionName>` with the APK and `update.json`. Without the staged file the release step skips with a notice and the workflow stays green.
