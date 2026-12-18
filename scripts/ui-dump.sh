#!/usr/bin/env bash
# Print the visible UI as text: resource-id (Compose test tags when testTagsAsResourceId is on), text, description, bounds.
# Use this instead of screenshots to verify screens.
set -euo pipefail
PREV_SCALE="$(adb shell settings get global animator_duration_scale 2>/dev/null | tr -d '\r' || true)"
RESTORE_SCALE=""
restore() {
  if [ -n "$RESTORE_SCALE" ]; then
    adb shell settings put global animator_duration_scale "$RESTORE_SCALE" >/dev/null 2>&1 || true
  fi
}
trap restore EXIT
adb shell rm -f /sdcard/pf-ui.xml >/dev/null 2>&1 || true
adb shell uiautomator dump /sdcard/pf-ui.xml >/dev/null 2>&1 || true
if ! adb shell test -s /sdcard/pf-ui.xml 2>/dev/null; then
  echo "uiautomator busy; pausing animations briefly" >&2
  if [ -n "$PREV_SCALE" ] && [ "$PREV_SCALE" != "0" ] && [ "$PREV_SCALE" != "null" ]; then
    RESTORE_SCALE="$PREV_SCALE"
    adb shell settings put global animator_duration_scale 0 >/dev/null 2>&1 || true
    sleep 1
  fi
  adb shell rm -f /sdcard/pf-ui.xml >/dev/null 2>&1 || true
  adb shell uiautomator dump /sdcard/pf-ui.xml >/dev/null 2>&1 || true
fi
adb exec-out cat /sdcard/pf-ui.xml | python3 -c '
import sys
import xml.etree.ElementTree as ET

raw = sys.stdin.read()
start = raw.find("<hierarchy")
if start < 0:
    sys.stderr.write("ui-dump: no hierarchy from uiautomator\n")
    sys.exit(1)
root = ET.fromstring(raw[start:])
for n in root.iter("node"):
    rid = n.get("resource-id", "") or "-"
    txt = n.get("text", "")[:60]
    desc = n.get("content-desc", "")[:50]
    bounds = n.get("bounds", "")
    if rid != "-" or txt or desc:
        print("%-40s | %-60s | %-50s | %s" % (rid, txt, desc, bounds))
'
