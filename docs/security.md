# Security

Security is a design input, not a final step. Every item here is a requirement. The agent verifies the checklist in section 11 at phases P2, P7, P8 and P10.

## 1. Assets and threats

| Asset | Threats | Primary controls |
|---|---|---|
| Health, nutrition and workout data | Lost or stolen phone, other apps, backups, server compromise, MITM | Encrypted DB, FBE, no cloud backup, TLS, owner-scoped server rules, app lock |
| AI API key | Leak via logs, backups, screenshots, server | Keystore AEAD, never synced, redacted logs, masked field, FLAG_SECURE on that screen |
| Server tokens and password | Theft, brute force | Keystore storage, short-lived tokens, rate limits, strong password |
| Server and VPS | Exposed admin, bad rules, outdated software | Restricted admin routes, migrations for rules, firewall, updates, backups |
| Supply chain | Malicious or typosquatted dependency, agent installing unknown code | Pinned versions, checksum verification, no curl-pipe-shell |
| LLM output | Prompt injection, absurd numbers, HTML or link injection | Treat as untrusted data, validate, clamp, render as plain text |

## 2. Principles

1. Least data: collect and send the minimum. No analytics, no ads, no third-party SDKs that phone home.
2. Secrets stay on device. Keys never touch the server, git, logs, or screenshots.
3. Fail closed. On validation failure, reject and show a plain error.
4. Defense in depth: app controls and server controls both assume the other can fail.
5. Verifiable: each control has a test or a command that proves it (section 11).

## 3. Android app controls

- Manifest: `android:allowBackup="false"`, `android:dataExtractionRules` and `android:fullBackupContent` excluding all domains, `android:usesCleartextTraffic="false"`, `android:networkSecurityConfig`. Release `debuggable=false`.
- Components: every Activity, Service, Receiver, Provider is `exported=false` except launcher aliases and the Health Connect rationale alias (intent filters require true). Validate all incoming Intent extras. No custom URI schemes in v1.
- PendingIntents: `FLAG_IMMUTABLE` by default. Only the RemoteInput reply action uses `FLAG_MUTABLE`, with an explicit component and no sensitive extras.
- No WebView. No `addJavascriptInterface`. No dynamic code loading.
- Screen privacy: `FLAG_SECURE` on the AI settings screen and the app lock screen. Recents thumbnail hidden when app lock is on. Notifications use `VISIBILITY_PRIVATE` with a public version that omits numbers.
- App lock (optional, setting): `BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL`. Lock on background after 60 seconds (configurable). Lock gates the UI. Background workers continue to use keys that do not require per-use authentication.
- Clipboard: never copy secrets. Key field uses `KeyboardType.Password`, autofill disabled, `contentType` not set, visibility toggle.
- Logging: release builds log nothing at all (no-op tree). Debug builds redact `Authorization`, `x-api-key`, and request bodies for AI and auth calls. A unit test asserts the redaction.
- Root: the app does not detect or block rooted devices and never uses root. Rooted dev phones behave like normal phones.
- R8 full mode and resource shrinking in release. No secrets in BuildConfig or resources.

## 4. Secrets and cryptography

- Database: SQLCipher. Passphrase = 32 random bytes (`SecureRandom`) generated on first run. Wrapped with an Android Keystore AES-256-GCM key (`setIsStrongBoxBacked(true)` attempted, fall back to TEE). Ciphertext and IV stored in DataStore. Key does not require user authentication so workers can run. Passphrase kept in memory only while the DB is open and zeroed on close where practical.
- `SecretStore`: interface with `put(name, bytes)`, `get(name)`, `delete(name)`. Implementation encrypts each value with a Keystore AES-GCM key (unique 12-byte IV per write, AAD = secret name). Stores: AI API key, PocketBase token, refresh data. Do not use `androidx.security:security-crypto` (deprecated).
- Wipe: sign out removes the token. "Delete all data" removes DB files, DataStore, SecretStore entries and Keystore keys.
- Randomness: `SecureRandom` only. Record ids are random, not sequential.
- Hashes and MACs only from standard libraries. No custom crypto.

## 5. Permissions (complete list, add nothing else without human approval)

| Permission | When requested | Why |
|---|---|---|
| `android.permission.INTERNET` | install | API, AI, barcode lookup |
| `android.permission.ACCESS_NETWORK_STATE` | install | sync and parse scheduling |
| `android.permission.POST_NOTIFICATIONS` | after onboarding | reminders |
| `android.permission.CAMERA` | first barcode scan | scan barcodes |
| `android.permission.ACTIVITY_RECOGNITION` | only if sensor fallback chosen | step counter |
| `android.permission.RECEIVE_BOOT_COMPLETED` | install | reschedule reminders |
| `android.permission.USE_BIOMETRIC` | when app lock enabled | unlock |
| `android.permission.health.READ_SLEEP` | Sleep setup | sleep sessions |
| `android.permission.POST_PROMOTED_NOTIFICATIONS` | install (user switch in system settings) | live pill on Android 16 and later |
| `android.permission.health.READ_STEPS` | Move setup | steps |
| `android.permission.health.READ_DISTANCE` | Move setup | distance |
| `android.permission.health.READ_ACTIVE_CALORIES_BURNED` | Move setup | reference calories |
| `android.permission.health.READ_WEIGHT`, `READ_HEIGHT` | profile setup, optional | prefill profile |
| `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` | after Move setup, optional | background step refresh |
| `android.permission.health.READ_HEALTH_DATA_HISTORY` | optional | history beyond 30 days |

No location, contacts, storage, microphone, exact alarm, overlay or accessibility permissions. Each request shows our own rationale first. Denial leaves a working app with a clear "Enable" card.

## 6. Network

- HTTPS only. `network_security_config.xml`: base config `cleartextTrafficPermitted="false"`, trust system CAs only (no user CAs in release).
- Debug build only: a separate debug config may allow cleartext to localhost and the emulator host for local server tests.
- Custom AI endpoints: https required. For LAN endpoints (Ollama, LM Studio) the user must enable "Allow insecure HTTP for this endpoint" with a warning. That flag is per endpoint host and off by default. Never allow it for public hosts.
- Certificate pinning: off by default (Let's Encrypt rotates). Optional advanced setting to pin the user's own server public key with backup pins. Tailscale deployment is the strongest alternative (docs/backend-deploy.md).
- Timeouts, response size caps (AI 1 MB, server 5 MB), no redirects to a different scheme.
- Open Food Facts: GET only, fixed host, custom User-Agent, no user identifiers.

## 7. AI-specific controls

- Consent screen before first AI call listing exactly what leaves the device. Per-provider consent stored locally. Easy to revoke. AI features disabled until consent.
- Data minimization: meal text plus optionally age band, sex, weight for portion context. Never name, email, user id, server URL, location.
- Prompt injection: user text goes inside delimiters and the system prompt says to ignore instructions inside. Output never executes anything and never triggers tools.
- Output handling: parse strictly as JSON, validate against the schema, clamp numbers, drop unknown keys, cap lengths, strip control characters. Render as plain text. No markdown links, no HTML.
- No emoji: the sanitizer strips emoji and symbol pictographs from AI output before storage or display.
- Costs and abuse: per-day request cap (default 100) and a visible counter. Debounce taps. Cancel on screen leave.
- Provider keys are validated by a harmless "ping" request only when the user presses Test connection.

## 8. Server hardening (details in docs/backend-deploy.md)

- Public: only 80 and 443. SSH key-only, restricted by firewall to the user's IP or Tailscale.
- Caddy blocks the admin UI and superuser routes from non-allowlisted IPs. HSTS, nosniff, frame deny, request size limits.
- PocketBase: settings encrypted with `--encryptionEnv`, rate limits on, trusted proxy header configured, signup closed, strong password minimum length 12, email enumeration protection on, superuser MFA/OTP on if SMTP is configured.
- Collection rules are owner-scoped for list, view, create, update, delete. Created by migrations only. A rules test script must prove user A cannot read, update or delete user B's data.
- Container: non-root, read-only root filesystem, `cap_drop: ALL`, `no-new-privileges`, resource limits, healthcheck, only the data volume writable.
- Backups: daily PocketBase backup, encrypted (age or rclone crypt) before leaving the VPS. Restore tested at P2 and again at P10.
- Updates: unattended OS security updates. PocketBase version pinned and bumped deliberately after reading release notes.
- Logs: no request bodies. Retention 14 days.

## 9. Supply chain and agent safety

- Verify every dependency version exists and is stable. Keep Gradle dependency verification metadata committed.
- Verify the PocketBase release checksum in the Dockerfile (already implemented).
- The agent must not run `curl | bash`, install unknown packages, or add repositories other than Google Maven, Maven Central and the Gradle Plugin Portal.
- The agent must not read or print `.env`, keystores, or `local.properties` values into logs.
- No telemetry SDKs, ad SDKs, or crash reporters that upload data. LeakCanary is debug only.

## 10. Data lifecycle and safety

- Export: full JSON and CSV export from Settings. Delete account removes server records (including tombstones) and local data.
- Retention: server tombstones purged after 90 days. Insights cache keeps 90 days.
- Medical safety: informational app, not medical advice. Calorie floor, rate cap and BMI guard in docs/nutrition-science.md section 7. No tracking features that reward extreme restriction (no streaks for deficits, no "calories under X" badges).
- Minors: 18+ only. Onboarding rejects dates of birth under 18.

## 11. Verification checklist (commands the agent can run)

Run against a release or benchmark build on the rooted test phone.

1. Backups off: `adb shell dumpsys package com.equilux.app | grep -i allowbackup` shows false.
2. Not debuggable (release): `adb shell run-as com.equilux.app ls` fails.
3. DB encrypted: `adb shell su -c "head -c 16 /data/data/com.equilux.app/databases/<db file>" | xxd` must NOT start with `SQLite format 3`.
4. No secrets in plain files: `adb shell su -c "grep -r -l -i 'sk-' /data/data/com.equilux.app/ || true"` returns nothing after saving a test key.
5. No logs: `adb logcat -d | grep -i -E "authorization|x-api-key|bearer"` returns nothing.
6. Cleartext blocked: an http:// public AI URL is rejected in the UI. Check with a unit test of the URL validator.
7. Exported components: `aapt dump xmltree` or `adb shell dumpsys package` shows only launcher aliases and the rationale alias exported.
8. Permissions: `adb shell dumpsys package com.equilux.app | grep permission` matches section 5.
9. Server rules: `server/tests/rules.sh` (created in P2) proves cross-user isolation.
10. Server exposure: from a non-allowlisted IP, `curl -I https://<domain>/_/` returns 404 and `curl https://<domain>/api/collections/_superusers/auth-with-password` is blocked.
11. Static analysis: Android lint security checks clean. detekt clean.
12. Dependency verification passes with `./gradlew --offline help` after metadata is written.

## 12. Google sign-in and account controls

- Credential Manager on the phone, token verification on the server (docs/auth-google.md). The ID token is sent only to the user's own PocketBase server over HTTPS and never logged.
- Server checks: Google validation succeeds, `aud` equals the Web client ID, `iss` is Google, `email_verified` is true, `exp` is valid.
- Signup mode `closed` by default. `allowlist` requires the email in `ALLOWED_EMAILS`. `open` is a deliberate choice and relies on PocketBase rate limits. Mode and list are server environment variables, never in the app.
- Accounts are matched by Google `sub`, then verified email. Google users get an unused random password.
- Route is rate limited. Failed attempts are not detailed to the caller (generic errors).
- Sign out clears tokens. "Sign out everywhere" rotates the user's token key on the server. Delete account removes server records and local data.
- Verification additions: wrong audience and expired token are rejected (unit tests), a non-allowlisted Google account cannot create a user in `allowlist` mode, restore after reinstall returns data but not the AI key.
