#!/usr/bin/env bash
# Smoke test the configured AI endpoint with a tiny JSON request.
# Usage: AI_KEY=... AI_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai AI_MODEL=gemini-2.5-flash scripts/ai-smoke.sh
set -euo pipefail
: "${AI_KEY:?AI_KEY is required}"
BASE="${AI_BASE_URL:-https://generativelanguage.googleapis.com/v1beta/openai}"
MODEL="${AI_MODEL:-gemini-2.5-flash}"
curl -fsS "$BASE/chat/completions" \
  -H "Authorization: Bearer $AI_KEY" \
  -H "Content-Type: application/json" \
  -d "{\"model\":\"$MODEL\",\"max_tokens\":16,\"messages\":[{\"role\":\"user\",\"content\":\"Return JSON {\\\"ok\\\":true}\"}]}" \
  | python3 -c 'import json,sys; d=json.load(sys.stdin); print(d["choices"][0]["message"]["content"][:120])'
