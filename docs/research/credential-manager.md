# Credential Manager Sign in with Google (verified 2026-12-15)

## Versions

- Pin stable: `androidx.credentials:credentials:1.6.0` and `androidx.credentials:credentials-play-services-auth:1.6.0`. Docs show 1.7.0-alpha03; AGENTS excludes alpha.
- `com.google.android.libraries.identity.googleid:googleid:1.2.1` (Google Maven, not Maven Central).
- Works on Android 4.4+; Play Services account picker used on the phone.

## Client API names

- `CredentialManager.create(context)` (create once in a client/repository; pass Activity context per call).
- Bottom sheet for existing authorized accounts:
  `GetGoogleIdOption.Builder().setFilterByAuthorizedAccounts(true).setServerClientId(WEB_CLIENT_ID).setAutoSelectEnabled(true).setNonce(nonce).build()`
- Fallback when `NoCredentialException` (no authorized accounts):
  `GetGoogleIdOption.Builder().setFilterByAuthorizedAccounts(false).setServerClientId(WEB_CLIENT_ID).setNonce(nonce).build()`
- Explicit button flow:
  `GetSignInWithGoogleOption.Builder(serverClientId = WEB_CLIENT_ID).setNonce(nonce).build()`
- Request: `GetCredentialRequest.Builder().addCredentialOption(option).build()`.
- Call `credentialManager.getCredential(request = request, context = MutableContextWrapper(activityContext))`. The official page (updated 2026-12-04) shows request first, context second; verify the exact overload against 1.6.0 when compiling.
- Response: `result.credential` is `CustomCredential` with type `GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL`; parse with `GoogleIdTokenCredential.createFrom(credential.data)` (throws `GoogleIdTokenParsingException`); read `idToken`.
- Sign out: `credentialManager.clearCredentialState(ClearCredentialStateRequest())`; also clear the stored PocketBase token in SecretStore.

## Nonce handling

- Generate 32 random bytes with `SecureRandom`, encode Base64 URL_SAFE, NO_WRAP, NO_PADDING; pass via `setNonce`.
- Google puts the nonce in the ID token's `nonce` claim. The server hook must compare it with the nonce sent in the request body. A client-generated nonce sent with the token only catches mismatch; true replay protection needs a server-issued one-time nonce (optional hardening, P2+).
- Verify Google ID token server-side: tokeninfo endpoint returns 200 and claims: `aud == GOOGLE_WEB_CLIENT_ID`, `iss` is accounts.google.com or https://accounts.google.com, `email_verified` true, `exp` future, `sub` and `email` present. Never log the token or claims.

## Server hook (PocketBase 0.40.6 JSVM) - verify at P2

- `routerAdd("POST", "/api/equilux/google-signin", (e) => { ... })`; body via `e.requestInfo().body`.
- Errors: `BadRequestError`, `UnauthorizedError`, `ForbiddenError`, `TooManyrequestsError` with generic messages.
- Lookup/create: `$app.findFirstRecordByData("users", "google_sub", sub)`, `$app.findAuthRecordByEmail("users", email)`, `new Record(collection)`, `record.setRandomPassword()`, `$app.save(record)`.
- Response: `$apis.recordAuthResponse(e, record, "google")`.
- The provided skeleton uses `$security.randomString(40)`; verify it exists in 0.40.6 or switch to `record.setRandomPassword()`. Add a route-level rate limit per `docs/security.md` section 8.
- Bootstrap gap: with `SIGNUP_MODE=closed` and an empty users collection, no account can ever be created. Allow the first verified Google user when the users count is zero, or document creating the first user via CLI.

## Google Cloud setup (human)

- Web application OAuth client ID is the server audience and `serverClientId` (public; pass via Gradle property `eq.googleWebClientId`).
- Android OAuth client per signing key (package com.equilux.app + SHA-1 of debug and release keystores).

## Sources

- https://developer.android.com/identity/sign-in/credential-manager-siwg
- https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation
- https://developer.android.com/identity/sign-in/credential-manager-troubleshooting-guide
- https://developer.android.com/jetpack/androidx/releases/credentials
