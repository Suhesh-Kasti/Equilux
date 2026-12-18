#!/usr/bin/env bash
# Build and install the release-signed app for testers (package com.equilux.app), keeping it alongside the dev build.
set -euo pipefail
./gradlew :app:assembleRelease --console=plain 2>&1 | tail -n 30
adb install -r app/build/outputs/apk/release/app-release.apk
