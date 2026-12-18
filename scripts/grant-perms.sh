#!/usr/bin/env bash
# Dev helper: grant runtime permissions to the debug build so tests do not need dialogs.
# Health Connect permissions may need to be granted in the Health Connect UI if pm grant is refused.
set -u
PKG="${EQ_PACKAGE:-com.equilux.app.debug}"
for p in \
  android.permission.POST_NOTIFICATIONS \
  android.permission.CAMERA \
  android.permission.ACTIVITY_RECOGNITION \
  android.permission.health.READ_STEPS \
  android.permission.health.READ_DISTANCE \
  android.permission.health.READ_ACTIVE_CALORIES_BURNED \
  android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND; do
  if adb shell pm grant "$PKG" "$p" >/dev/null 2>&1; then
    echo "granted  $p"
  else
    echo "skipped  $p (not declared yet or needs the UI)"
  fi
done
