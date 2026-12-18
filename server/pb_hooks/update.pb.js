/// <reference path="../pb_data/types.d.ts" />
// Public OTA manifest for Equilux. Reads the latest GitHub Release update.json
// so every CI release stays in sync; falls back to APP_UPDATE_* environment variables.
routerAdd("GET", "/api/equilux/update", (c) => {
  const manifestUrl = $os.getenv("APP_UPDATE_MANIFEST_URL") || "https://github.com/Suhesh-Kasti/Equilux/releases/latest/download/update.json"
  try {
    const sep = manifestUrl.indexOf("?") >= 0 ? "&" : "?"
    const bustUrl = manifestUrl + sep + "_ts=" + Date.now()
    const res = $http.send({ url: bustUrl, method: "GET", timeout: 8, headers: { "Accept": "application/json", "Cache-Control": "no-cache" } })
    if (res.statusCode === 200 && res.json && res.json.versionCode) {
      const m = res.json
      const bullets = (m.changelog || "")
        .split("\n")
        .map((line) => line.trim())
        .filter((line) => line.startsWith("- "))
        .map((line) => line.slice(2))
      return c.json(200, {
        version_code: parseInt(m.versionCode, 10),
        version_name: m.versionName,
        apk_url: m.apkUrl,
        sha256: (m.sha256 || "").toLowerCase(),
        size_bytes: parseInt(m.sizeBytes, 10),
        changelog: bullets.length ? bullets : [(m.changelog || "Bug fixes and improvements").replace(/\s+/g, " ").trim()],
      })
    }
  } catch (err) {
    // Fall back to environment configuration below.
  }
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
