# Google sign-in and restore after reinstall

Why: Auto Backup is disabled for privacy, so the server is the restore path. Signing in with Google on a new install pulls everything back. Email and password stays as a fallback.

## 1. Flow

1. Welcome screen offers "Continue with Google" and "Restore with Google" (same action; the server decides new or returning).
2. App uses Credential Manager with the Sign in with Google option and the Web client ID as `serverClientId`. It sends a random nonce generated with SecureRandom (Base64 URL-safe). The server compares the token's nonce claim with the request nonce; a server-issued one-time nonce is optional hardening.
3. App receives a Google ID token and posts it to `POST /api/equilux/google-signin` on the user's PocketBase server.
4. The server hook verifies the token, applies the signup mode, finds or creates the user, and returns a normal PocketBase auth response (token plus record).
5. App stores the token in SecretStore. If a profile exists on the server the app shows "Welcome back", pulls the profile first, then all collections with a progress indicator, marks onboarding done, and opens Today. Otherwise it continues onboarding.
6. Reminder cards after restore: "Add your AI key again" (keys never sync) and "Re-enable notifications and Health Connect".

## 2. Android client

- Dependencies: `androidx.credentials:credentials`, `androidx.credentials:credentials-play-services-auth`, `com.google.android.libraries.identity.googleid:googleid` (resolve stable versions).
- Use `GetSignInWithGoogleOption` for the explicit button flow (alternatively `GetGoogleIdOption` for one-tap). Parse `GoogleIdTokenCredential` and read `idToken`. Handle cancellation, `NoCredentialException`, Play Services missing, and network errors with kind messages.
- The Web client ID is public. Provide it through the Gradle property `eq.googleWebClientId` (build config field), not hardcoded in sources.
- Sign out clears the token and keeps local data (the user can keep using the app signed out). "Delete account" removes server data and local data after confirmation.

## 3. Server hook (server/pb_hooks/google_signin.pb.js)

A starting skeleton is provided. The agent verifies every PocketBase JSVM call against the docs for the pinned version and writes tests.
- Verify with Google (the tokeninfo endpoint validates the signature server-side): require HTTP 200, `aud` equal to `GOOGLE_WEB_CLIENT_ID`, `iss` accounts.google.com, `email_verified` true, `exp` in the future, and the token `nonce` claim equal to the request body nonce. Optional hardening: issue a short-lived server nonce and require it in the token, or verify signatures locally with Google's published keys in a custom PocketBase build.
- Signup modes from the environment (`SIGNUP_MODE`): `closed` (only existing users can sign in), `allowlist` (new users only if their email is in `ALLOWED_EMAILS`), `open`. Default `closed`. Bootstrap: when the users collection is empty, allow the first verified Google account even in closed mode so a fresh server can be onboarded.
- PocketBase 0.40.6 note: use `record.setRandomPassword()` (documented) instead of assuming `$security.randomString`; verify `$http.send` response fields against the bundled 0.40.6 types.d.ts.
- Users are matched by `google_sub` first, then by verified email (linking an existing email account once).
- Google users get a random long password they never use. They can set one later.
- Rate limit the route in PocketBase settings. Never log tokens.

## 4. Human setup (Google Cloud Console), summarized in docs/backend-deploy.md section 12

Create a project, configure the OAuth consent screen (Testing mode is fine for personal use; add test users), create a Web application client (its ID is the server audience) and an Android client (package `com.equilux.app` plus the SHA-1 of the signing key). Debug and release builds have different SHA-1s, so create an Android client for each. Get the debug SHA-1 with `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`.

## 5. Tests

Unit tests with recorded responses for: valid token, wrong audience, expired, unverified email, closed mode rejection, allowlist acceptance and rejection, account linking by email, repeated sign-in idempotency. Device test: install, sign in, create data, uninstall, reinstall, restore, verify data and that AI key is absent.

## 6. Fixing "Sign-in cancelled" (package / SHA-1 registration)

Google Play Services returns `GetCredentialCancellationException` when the signing certificate is not registered for the package. Check logcat for:

`This android application is not registered to use OAuth2.0, please confirm the package name and SHA-1 certificate fingerprint match what you registered in Google Developer Console.`

Register Android OAuth clients in Google Cloud Console (same project as the Web client):

| Android OAuth client package name | SHA-1 certificate fingerprint |
|---|---|
| `com.equilux.app.debug` | debug signing key SHA-1 |
| `com.equilux.app` | release signing key SHA-1 |

Get the local debug key fingerprint:

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA1:
```

The Equilux CI release workflow requires a stable signing keystore. Add these repository secrets (Settings -> Secrets and variables -> Actions) using the same keystore whose SHA-1 is registered for `com.equilux.app`:

- `ANDROID_KEYSTORE_BASE64`: `base64 -w0 <keystore path>`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

For the local debug keystore these are `base64 -w0 ~/.android/debug.keystore`, `android`, `androiddebugkey`, `android`. If the Android OAuth client is created after a release was already installed with a different signature, uninstall that build once and install the newly signed release. Every future CI/OTA build keeps the same signature.
