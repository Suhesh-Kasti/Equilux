/// <reference path="../pb_data/types.d.ts" />
// Public update manifest for Equilux OTA. Configure via environment variables on the server.
routerAdd("GET", "/api/equilux/update", (c) => {
  const versionCode = parseInt($os.getenv("APP_UPDATE_VERSION_CODE") || "1", 10)
  const versionName = $os.getenv("APP_UPDATE_VERSION_NAME") || "1.0.0"
  return c.json(200, {
    version_code: versionCode,
    version_name: versionName,
    apk_url: $os.getenv("APP_UPDATE_APK_URL") || "https://equilux.suhesh.com.np/downloads/equilux.apk",
    sha256: ($os.getenv("APP_UPDATE_SHA256") || "").toLowerCase(),
    size_bytes: parseInt($os.getenv("APP_UPDATE_SIZE_BYTES") || "0", 10),
    changelog: ($os.getenv("APP_UPDATE_CHANGELOG") || "Bug fixes and improvements").split("|"),
  })
})
