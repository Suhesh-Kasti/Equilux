#!/usr/bin/env bash
# Server API rules test: cross-user isolation, signup closed, unauth rejection, owner spoof rejection.
# Usage:
#   PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... server/tests/rules.sh
# Env:
#   BASE_URL        default https://localhost:8443 (Caddy local internal TLS)
#   CURL_OPTS       default "-sk"; set empty for production certificates
#   CHECK_ADMIN_ROUTES=1  also assert /_/ returns 404 (run from a non-allowlisted IP)
set -euo pipefail

BASE_URL="${BASE_URL:-https://localhost:8443}"
ADMIN_BASE_URL="${ADMIN_BASE_URL:-$BASE_URL}"
CURL_OPTS="${CURL_OPTS:--sk}"
ADMIN_EMAIL="${PB_ADMIN_EMAIL:?PB_ADMIN_EMAIL is required}"
ADMIN_PASSWORD="${PB_ADMIN_PASSWORD:?PB_ADMIN_PASSWORD is required}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

fail() { echo "FAIL: $*" >&2; exit 1; }
pass() { echo "ok: $*"; }

api_at() {
  local base="$1" method="$2" path="$3" token="${4:-}" body="${5:-}"
  local args=(-sS -X "$method" -H "Content-Type: application/json" -o "$TMP/body" -w "%{http_code}")
  # shellcheck disable=SC2086
  args+=($CURL_OPTS)
  if [ -n "$token" ]; then args+=(-H "Authorization: $token"); fi
  if [ -n "$body" ]; then args+=(-d "$body"); fi
  curl "${args[@]}" "$base$path"
}
api() { api_at "$BASE_URL" "$@"; }
admin_api() { api_at "$ADMIN_BASE_URL" "$@"; }
json() { python3 -c "import json,sys; d=json.load(open('$TMP/body')); print(eval(sys.argv[1]))" "$1"; }
expect_status() {
  local actual="$1"; shift
  for allowed in "$@"; do [ "$actual" = "$allowed" ] && return 0; done
  fail "expected status $* but got $actual: $(head -c 300 "$TMP/body")"
}
field() { json "d${1}"; }

# Admin auth
status=$(admin_api POST "/api/collections/_superusers/auth-with-password" "" \
  "$(python3 -c 'import json,sys; print(json.dumps({"identity":sys.argv[1],"password":sys.argv[2]}))' "$ADMIN_EMAIL" "$ADMIN_PASSWORD")")
expect_status "$status" 200
ADMIN_TOKEN=$(field "['token']")
[ -n "$ADMIN_TOKEN" ] || fail "no admin token"

STAMP="$(date +%s)-$RANDOM"
USER_A="rules-a-$STAMP@equilux.test"
USER_B="rules-b-$STAMP@equilux.test"
PASSWORD="RuleTestPassword-$STAMP-long"
create_user() {
  local email="$1" body status
  body=$(python3 -c 'import json,sys; print(json.dumps({"email":sys.argv[1],"password":sys.argv[2],"passwordConfirm":sys.argv[2],"emailVisibility":False,"verified":True}))' "$email" "$PASSWORD")
  status=$(admin_api POST "/api/collections/users/records" "$ADMIN_TOKEN" "$body")
  expect_status "$status" 200 201
  field "['id']"
}
USER_A_ID=$(create_user "$USER_A")
USER_B_ID=$(create_user "$USER_B")

cleanup() {
  admin_api DELETE "/api/collections/users/records/$USER_A_ID" "$ADMIN_TOKEN" >/dev/null 2>&1 || true
  admin_api DELETE "/api/collections/users/records/$USER_B_ID" "$ADMIN_TOKEN" >/dev/null 2>&1 || true
}
trap 'cleanup; rm -rf "$TMP"' EXIT

auth_user() {
  local email="$1" body status
  body=$(python3 -c 'import json,sys; print(json.dumps({"identity":sys.argv[1],"password":sys.argv[2]}))' "$email" "$PASSWORD")
  status=$(api POST "/api/collections/users/auth-with-password" "" "$body")
  expect_status "$status" 200
  field "['token']"
}
TOKEN_A=$(auth_user "$USER_A")
TOKEN_B=$(auth_user "$USER_B")
[ -n "$TOKEN_A" ] && [ -n "$TOKEN_B" ] || fail "missing user tokens"

# Signup must be closed
status=$(api POST "/api/collections/users/records" "" "$(python3 -c 'import json,sys; print(json.dumps({"email":sys.argv[1],"password":sys.argv[2],"passwordConfirm":sys.argv[2]}))' "rules-open-$STAMP@equilux.test" "$PASSWORD")")
case "$status" in 400|401|403|404) pass "public signup rejected ($status)";; *) fail "public signup returned $status";; esac

# Unauthenticated requests leak nothing
status=$(api GET "/api/collections/profiles/records")
expect_status "$status" 200
[ "$(field "['totalItems']")" = "0" ] || fail "unauthenticated list returned records"
pass "unauthenticated list returns no records"

# Create profile for A, spoofed owner rejected
PROFILE_A=$(python3 -c 'import json,sys; print(json.dumps({"owner":sys.argv[1],"client_updated":1000,"deleted":False,"sex":"female","birth_date":"1996-04-12","height_cm":165,"weight_kg":60,"activity_level":"light","goal":"maintain","target_weight_kg":60,"weekly_rate_kg":0.25,"experience":"beginner","step_goal":8000,"kcal_target":1900,"protein_target_g":96,"carbs_target_g":220,"fat_target_g":57,"water_goal_ml":2100,"units":"metric","targets_override":{}}))' "$USER_A_ID")
SPOOF_A=$(python3 -c 'import json,sys; print(json.dumps({"owner":sys.argv[1],"client_updated":1000,"deleted":False,"sex":"female","birth_date":"1996-04-12","height_cm":165,"weight_kg":60,"activity_level":"light","goal":"maintain","target_weight_kg":60,"weekly_rate_kg":0.25,"experience":"beginner","step_goal":8000,"kcal_target":1900,"protein_target_g":96,"carbs_target_g":220,"fat_target_g":57,"water_goal_ml":2100,"units":"metric","targets_override":{}}))' "$USER_B_ID")
status=$(api POST "/api/collections/profiles/records" "" "$PROFILE_A")
case "$status" in 400|401|403|404) pass "unauthenticated create rejected ($status)";; *) fail "unauthenticated create returned $status";; esac
status=$(api POST "/api/collections/profiles/records" "$TOKEN_A" "$SPOOF_A")
case "$status" in 400|403|404) pass "owner spoof create rejected ($status)";; *) fail "owner spoof create returned $status";; esac
status=$(api POST "/api/collections/profiles/records" "$TOKEN_A" "$PROFILE_A")
expect_status "$status" 200 201
PROFILE_ID=$(field "['id']")
[ "$(field "['owner']")" = "$USER_A_ID" ] || fail "profile owner was not forced to A"
pass "profile created by owner A"

# B cannot list, view, update, delete A's profile
status=$(api GET "/api/collections/profiles/records?perPage=100" "$TOKEN_B")
expect_status "$status" 200
COUNT_B=$(field "['totalItems']")
[ "$COUNT_B" = "0" ] || fail "user B listed $COUNT_B profiles (expected 0)"
pass "user B list isolation"
status=$(api GET "/api/collections/profiles/records/$PROFILE_ID" "")
expect_status "$status" 401 403 404
status=$(api GET "/api/collections/profiles/records/$PROFILE_ID" "$TOKEN_B")
expect_status "$status" 404 403
status=$(api PATCH "/api/collections/profiles/records/$PROFILE_ID" "$TOKEN_B" '{"weight_kg":99,"owner":"'"$USER_B_ID"'","client_updated":2000}')
expect_status "$status" 404 403
status=$(api DELETE "/api/collections/profiles/records/$PROFILE_ID" "$TOKEN_B")
expect_status "$status" 404 403
pass "user B cannot view/update/delete A profile"

# A can view own, and cannot reassign owner to B
status=$(api PATCH "/api/collections/profiles/records/$PROFILE_ID" "$TOKEN_A" '{"weight_kg":61,"owner":"'"$USER_B_ID"'","client_updated":2000}')
case "$status" in 400|403|404) pass "owner reassignment rejected ($status)";; *) fail "owner reassignment returned $status";; esac
status=$(api GET "/api/collections/profiles/records/$PROFILE_ID" "$TOKEN_A")
expect_status "$status" 200
[ "$(field "['owner']")" = "$USER_A_ID" ] || fail "owner changed after update attempt"
pass "owner A reads own profile"

# step_days isolation
STEP_A=$(python3 -c 'import json,sys; print(json.dumps({"owner":sys.argv[1],"client_updated":1000,"deleted":False,"local_date":"2026-12-17","steps":8420,"distance_m":6100,"active_kcal":320,"source":"hc","goal_at_time":8000}))' "$USER_A_ID")
status=$(api POST "/api/collections/step_days/records" "$TOKEN_A" "$STEP_A")
expect_status "$status" 200 201
STEP_ID=$(field "['id']")
status=$(api GET "/api/collections/step_days/records/$STEP_ID" "$TOKEN_B")
expect_status "$status" 404 403
status=$(api GET "/api/collections/step_days/records?perPage=100" "$TOKEN_B")
expect_status "$status" 200
[ "$(field "['totalItems']")" = "0" ] || fail "user B listed step_days"
pass "step_days isolation"

# user_prefs isolation
PREFS_A=$(python3 -c 'import json,sys; print(json.dumps({"owner":sys.argv[1],"client_updated":1000,"deleted":False,"prefs_json":{"appearance":{"themePack":"CLOUD"}}}))' "$USER_A_ID")
status=$(api POST "/api/collections/user_prefs/records" "$TOKEN_A" "$PREFS_A")
expect_status "$status" 200 201
PREFS_ID=$(field "['id']")
status=$(api GET "/api/collections/user_prefs/records/$PREFS_ID" "$TOKEN_B")
expect_status "$status" 404 403
status=$(api GET "/api/collections/user_prefs/records?perPage=100" "$TOKEN_B")
expect_status "$status" 200
[ "$(field "['totalItems']")" = "0" ] || fail "user B listed user_prefs"
pass "user_prefs isolation"

# Google hook rejects missing token/nonce without calling Google
status=$(api POST "/api/equilux/google-signin" "" '{"nonce":"abc"}')
expect_status "$status" 400
status=$(api POST "/api/equilux/google-signin" "" '{"id_token":"not-a-token","nonce":""}')
expect_status "$status" 400
pass "google sign-in hook rejects missing token/nonce"

if [ "${CHECK_ADMIN_ROUTES:-0}" = "1" ]; then
  status=$(api GET "/_/")
  expect_status "$status" 404
  status=$(api GET "/api/collections/_superusers/auth-with-password")
  case "$status" in 404|405) pass "admin route blocked ($status)";; *) fail "admin route returned $status";; esac
fi

echo "RULES TEST GREEN"
