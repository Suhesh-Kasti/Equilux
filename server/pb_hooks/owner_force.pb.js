/// <reference path="../pb_data/types.d.ts" />

// Force owner to the authenticated app user on create/update requests.
// Rules still require the request body owner to match the auth user on create.
onRecordCreateRequest((e) => {
  const users = $app.findCollectionByNameOrId("users")
  if (e.auth && e.auth.collectionId === users.id) {
    e.record.set("owner", e.auth.id)
  }
  e.next()
}, "profiles", "step_days", "user_prefs")

onRecordUpdateRequest((e) => {
  const users = $app.findCollectionByNameOrId("users")
  if (e.auth && e.auth.collectionId === users.id) {
    e.record.set("owner", e.auth.id)
  }
  e.next()
}, "profiles", "step_days", "user_prefs")
