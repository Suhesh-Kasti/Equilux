/// <reference path="../pb_data/types.d.ts" />

// Purge tombstones older than 90 days once a day.
cronAdd("purge_tombstones", "30 3 * * *", () => {
  const cutoff = Date.now() - 90 * 24 * 60 * 60 * 1000
  const collections = ["profiles", "step_days", "user_prefs"]
  for (const name of collections) {
    let records = []
    try {
      records = $app.findRecordsByFilter(name, "deleted = true && client_updated < " + cutoff, "client_updated", 500, 0)
    } catch (_) {
      continue
    }
    for (const record of records) {
      try {
        $app.delete(record)
      } catch (_) {}
    }
  }
})
