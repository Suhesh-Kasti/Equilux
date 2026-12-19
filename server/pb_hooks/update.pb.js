/// <reference path="../pb_data/types.d.ts" />
// Public OTA manifest for Equilux. Fetches the server manifest and latest GitHub release manifest,
// returns the highest versionCode, and falls back to APP_UPDATE_* env variables.
routerAdd("GET", "/api/equilux/update", (c) => {
  const envUrl = $os.getenv("APP_UPDATE_MANIFEST_URL") || "https://equilux.suhesh.com.np/downloads/update.json"
  const urls = [envUrl, "https://github.com/Suhesh-Kasti/Equilux/releases/latest/download/update.json"]
  let best = null
  for (let i = 0; i < urls.length; i++) {
    try {
      const url = urls[i]
      const sep = url.indexOf("?") >= 0 ? "&" : "?"
      const res = $http.send({
        url: url + sep + "_ts=" + Date.now(),
        method: "GET",
        timeout: 6,
        headers: { "Accept": "application/json", "Cache-Control": "no-cache" },
      })
      if (res.statusCode === 200 && res.json && res.json.versionCode && res.json.apkUrl) {
        const m = res.json
        const raw = m.changelog || ""
        let bullets = []
        if (Array.isArray(raw)) {
          bullets = raw
        } else {
          bullets = String(raw)
            .split("\n")
            .map((line) => line.trim())
            .filter((line) => line.startsWith("- "))
            .map((line) => line.slice(2))
        }
        if (!bullets.length) {
          bullets = [String(raw || "Bug fixes and improvements").replace(/\s+/g, " ").trim()]
        }
        const candidate = {
          version_code: parseInt(m.versionCode, 10),
          version_name: m.versionName || "1.0.0",
          apk_url: m.apkUrl,
          sha256: String(m.sha256 || "").toLowerCase(),
          size_bytes: parseInt(m.sizeBytes || 0, 10),
          changelog: bullets,
        }
        if (!best || candidate.version_code > best.version_code) best = candidate
      }
    } catch (err) {
      // Try next manifest source.
    }
  }
  if (best) return c.json(200, best)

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
