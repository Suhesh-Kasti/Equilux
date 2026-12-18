/// <reference path="../pb_data/types.d.ts" />

// POST /api/equilux/google-signin   body: { "id_token": "<Google ID token>", "nonce": "<random nonce>" }
// Verifies a Google ID token, applies SIGNUP_MODE, and returns a normal PocketBase auth response.
// Environment: GOOGLE_WEB_CLIENT_ID, SIGNUP_MODE (closed|allowlist|open), ALLOWED_EMAILS (comma separated)
routerAdd("POST", "/api/equilux/google-signin", (e) => {
  const body = e.requestInfo().body || {}
  const idToken = String(body.id_token || "")
  const nonce = String(body.nonce || "")
  if (!idToken || idToken.length > 4096 || !nonce || nonce.length > 256) {
    throw new BadRequestError("Missing or invalid token")
  }

  const res = $http.send({
    url: "https://oauth2.googleapis.com/tokeninfo?id_token=" + encodeURIComponent(idToken),
    method: "GET",
    timeout: 10,
  })
  if (res.statusCode !== 200) {
    throw new UnauthorizedError("Sign-in failed")
  }

  const claims = res.json || {}
  const expectedAud = $os.getenv("GOOGLE_WEB_CLIENT_ID")
  const issOk = claims.iss === "https://accounts.google.com" || claims.iss === "accounts.google.com"
  const verified = String(claims.email_verified) === "true"
  const notExpired = Number(claims.exp) * 1000 > Date.now()
  const nonceOk = String(claims.nonce || "") === nonce
  if (!expectedAud || claims.aud !== expectedAud || !issOk || !verified || !notExpired || !nonceOk || !claims.sub || !claims.email) {
    throw new UnauthorizedError("Sign-in failed")
  }

  const email = String(claims.email).toLowerCase()
  const sub = String(claims.sub)
  const mode = ($os.getenv("SIGNUP_MODE") || "closed").toLowerCase()
  const allowed = ($os.getenv("ALLOWED_EMAILS") || "")
    .toLowerCase()
    .split(",")
    .map((x) => x.trim())
    .filter((x) => x.length > 0)

  let user = null
  try {
    user = $app.findFirstRecordByData("users", "google_sub", sub)
  } catch (_) {
    user = null
  }
  if (!user) {
    try {
      user = $app.findAuthRecordByEmail("users", email)
      user.set("google_sub", sub)
      $app.save(user)
    } catch (_) {
      user = null
    }
  }
  if (!user) {
    const bootstrap = $app.countRecords("users") === 0
    const canCreate = bootstrap || mode === "open" || (mode === "allowlist" && allowed.includes(email))
    if (!canCreate) {
      throw new ForbiddenError("Sign-up is not available for this account")
    }
    const users = $app.findCollectionByNameOrId("users")
    user = new Record(users)
    user.set("email", email)
    user.set("google_sub", sub)
    user.setVerified(true)
    user.setRandomPassword()
    $app.save(user)
  }

  return $apis.recordAuthResponse(e, user, "google")
})
