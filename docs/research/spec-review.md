# Spec review: skeptical senior architect pass (2026-12-15)

Ranked by impact. Each item gives the finding, decision, and spec patch.

## 1. Live pill Tier A may never promote (High)
Android 16 Live Updates are for ongoing, user-initiated, time-sensitive activities with a start and
end. Google lists ambient info and quick-access shortcuts as inappropriate. An all-day steps or water
pill can request promotion and still not be promoted; reposting a dismissed Live Update risks the
user revoking the permission. Decision: Tier A means "request promotion": standard ProgressStyle
notification, setOngoing(true), setRequestPromotedOngoing(true), setShortCriticalText(...), no custom
views, channel not IMPORTANCE_MIN. Detect actual state with FLAG_PROMOTED_ONGOING and
canPostPromotedNotifications(); when not promoted, the same notification is normal Tier B. Settings
shows the actual state (chip / ongoing / off). Never repost after dismissal (deleteIntent).
Patched PRD F11-02, integrations section 7, live-and-smart-notifications section 1.

## 2. Open Food Facts v2 is deprecated; v3.6 changed nutrient shape (High)
v2 is marked deprecated but still supported. Live check: v3.6 product.nutriments is empty; nutrients
moved to product.nutrition.aggregated_set.nutrients ({value, unit, source_per}). v2 and unversioned
v3 still return flat per-100g nutriments. Decision: P8 pins the v2 endpoint behind one client
interface for a later v3.6 move. Never read v3.6 product.nutriments. Patched integrations 3.2.

## 3. Toolchain and dependency drift (High)
AGP 9 enables built-in Kotlin and rejects org.jetbrains.kotlin.android. Compose BOM 2026.12.00 ships
material3 1.5.0 and requires compileSdk >= 37.1 (AndroidX core 1.19.1 / Compose 1.13.1); the stable
Android 17 platform is android-37.2 in repository2-3.xml (repository2-1 is stale at 36). Hilt 2.61
reads Kotlin metadata up to 2.4.0, so Kotlin 2.5.0 fails Hilt processing; Kotlin 2.4.21 is the
newest supported by Hilt and its table tops out at Gradle 9.7.0 (AGP 9.5 needs >= 9.6.0).
MaterialKolor 6.x renamed its artifact to material-kolor-material3. googleid 1.2.1 is on Google
Maven. Health Connect stable is 1.1.0. PocketBase latest stable is 0.40.6, not 0.30.0.
Decision: Gradle 9.7.0, AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.15, Compose BOM 2026.12.00, JDK 17,
compileSdk 37.2 (compileSdk 37, compileSdkMinor 2), targetSdk 37, build-tools 36.0.0, Health Connect
1.1.0, MaterialKolor 6.1.0, PocketBase 0.40.6; all pinned in libs.versions.toml. Patched architecture
and .env.example.

## 4. Local server stack is not deterministic (Medium)
Compose requires DOMAIN, ACME_EMAIL and bound 80/443 for Caddy; ACME for a placeholder domain fails
locally, and .env.example pinned 0.30.0. Decision: .env.example PB_VERSION=0.40.6. Local bring-up
uses DOMAIN=localhost (Caddy internal CA, no external ACME) and a gitignored server/.env with
dev-only values; health at http://127.0.0.1:8090/api/health. If 80/443 are busy, start only
pocketbase locally.

## 5. Google sign-in bootstrap and nonce (Medium)
With SIGNUP_MODE=closed and zero users, no Google account can create the first user. A
client-generated nonce sent with the token only catches mismatch; it is not replay-proof without a
server-issued one-time value. The skeleton calls $security.randomString; 0.40.6 documents
record.setRandomPassword(), and $http.send response fields must be checked against 0.40.6 types.d.ts.
Decision: P2 verifies the hook against 0.40.6 types.d.ts, uses record.setRandomPassword(), compares
the token nonce claim with the request nonce, allows the first Google user when users is empty, and
adds route rate limiting and tests. Patched auth-google.md.

## 6. Health Connect details (Medium)
1.1.0 keeps aggregateGroupByPeriod, but period buckets require LocalDateTime bounds (Instant throws
IllegalStateException). Activity and Sleep dedup uses the user's app priority list. Reads stop at 30
days before first grant without READ_HEALTH_DATA_HISTORY. Background reads need the permission and
feature status (feature unavailable on Android 13 and lower). Decision: pin 1.1.0, LocalDateTime for
daily buckets, always aggregate (never sum raw records), 30-day backfill default, feature-check
background reads. Patched integrations section 1.

## 7. Security and data gaps (Medium)
- Keep the SQLCipher wrapped passphrase ciphertext in DataStore only (security.md section 4).
- P2 rules script must test the notifications update rule restricted to read, owner spoofing, and
  cross-user isolation.
- AI output and server responses stay untrusted; validate, clamp, strip emoji at the boundary.
- Release stays cleartext-blocked; debug cleartext only for localhost tests.
Decision: enforce in the P2 security checklist. No scope change now.

## 8. UX and performance guardrails (Low-Medium)
Keep the 5-card Today limit, notification budget and quiet hours, one shared glass backdrop with
auto-downgrade, gentle 18+ validation, and non-negotiable calorie floors. Baseline profile
generation on OnePlus needs "Disable permission monitoring" off in Developer options.

## 9. P0 scope check
No blocker needs a human decision under AGENTS section 3. Proceed to P0 with these decisions.
