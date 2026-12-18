#!/usr/bin/env bash
# Reset frame stats, scroll the screen for a while, print jank statistics.
# Usage: scripts/jank-report.sh [swipe_pairs]   (default 10). Open the screen under test first.
set -euo pipefail
PKG="${EQ_PACKAGE:-com.equilux.app.debug}"
PAIRS="${1:-10}"
SIZE="$(adb shell wm size | tr -d '\r' | awk -F': ' 'END{print $2}')"
W="${SIZE%x*}"; H="${SIZE#*x}"
X=$((W / 2)); Y1=$((H * 3 / 4)); Y2=$((H / 4))

adb shell dumpsys gfxinfo "$PKG" reset >/dev/null
for _ in $(seq 1 "$PAIRS"); do
  adb shell input swipe "$X" "$Y1" "$X" "$Y2" 300
  adb shell input swipe "$X" "$Y2" "$X" "$Y1" 300
done
adb shell dumpsys gfxinfo "$PKG" | grep -E "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile"
echo "Budget: janky under 1 percent, 90th at most 8ms, 99th at most 16ms (docs/testing-performance.md)."
