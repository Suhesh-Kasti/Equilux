#!/usr/bin/env bash
# Build, install and launch the optimized dev app (same .debug package, Design lab enabled),
# then print recent warnings and errors. Use EQ_USE_DEBUG=1 to install the plain debug APK.
set -euo pipefail
PKG="${EQ_PACKAGE:-com.equilux.app.debug}"

if [ "${EQ_USE_DEBUG:-0}" = "1" ]; then
  ./gradlew :app:installDebug --console=plain 2>&1 | tail -n 40
else
  ./gradlew :app:assembleDev --console=plain 2>&1 | tail -n 40
  adb install -r app/build/outputs/apk/dev/app-dev.apk 2>&1 | tail -n 10
fi

adb shell am force-stop "$PKG" || true
adb logcat -c || true
ALIAS_CLASS="$(adb shell dumpsys package "$PKG" 2>/dev/null | tr -d '\r' | awk '/enabledComponents:/{flag=1;next} flag && /IconAlias/{print $1; exit}')"
: "${ALIAS_CLASS:=com.equilux.app.IconAliasDaybreak}"
adb shell am start -W -n "$PKG/$ALIAS_CLASS" >/dev/null 2>&1
sleep 3

PID="$(adb shell pidof -s "$PKG" 2>/dev/null | tr -d '\r' || true)"
if [ -z "$PID" ]; then
  echo "App process not running. Recent crash log:"
  adb logcat -d -b crash -t 60 || true
  exit 1
fi
echo "Running as pid $PID. Warnings and errors since launch:"
adb logcat -d --pid="$PID" '*:W' | tail -n 40
