/// <reference path="../pb_data/types.d.ts" />

const SYNC_LIST_RULE = '@request.auth.id != "" && owner = @request.auth.id'
const SYNC_CREATE_RULE = '@request.auth.id != "" && @request.body.owner = @request.auth.id'
const SYNC_UPDATE_RULE = '@request.auth.id != "" && owner = @request.auth.id && (@request.body.owner:isset = false || @request.body.owner = @request.auth.id)'

migrate((app) => {
  const users = app.findCollectionByNameOrId("users")
  const collection = new Collection({
    name: "user_prefs",
    type: "base",
    listRule: SYNC_LIST_RULE,
    viewRule: SYNC_LIST_RULE,
    createRule: SYNC_CREATE_RULE,
    updateRule: SYNC_UPDATE_RULE,
    deleteRule: SYNC_LIST_RULE,
    fields: [
      { name: "owner", type: "relation", required: true, collectionId: users.id, cascadeDelete: true, maxSelect: 1 },
      { name: "client_updated", type: "number", required: false, min: 0 },
      { name: "deleted", type: "bool", required: false },
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
      { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
      { name: "prefs_json", type: "json", required: false, maxSize: 20480 },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_user_prefs_owner_uq ON user_prefs (owner)",
      "CREATE INDEX idx_user_prefs_sync ON user_prefs (owner, updated, id)",
    ],
  })
  app.save(collection)
}, (app) => {
  try {
    app.delete(app.findCollectionByNameOrId("user_prefs"))
  } catch (_) {}
})
