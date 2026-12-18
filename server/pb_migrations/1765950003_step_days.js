/// <reference path="../pb_data/types.d.ts" />

const SYNC_LIST_RULE = '@request.auth.id != "" && owner = @request.auth.id'
const SYNC_CREATE_RULE = '@request.auth.id != "" && @request.body.owner = @request.auth.id'
const SYNC_UPDATE_RULE = '@request.auth.id != "" && owner = @request.auth.id && (@request.body.owner:isset = false || @request.body.owner = @request.auth.id)'

migrate((app) => {
  const users = app.findCollectionByNameOrId("users")
  const collection = new Collection({
    name: "step_days",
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
      { name: "local_date", type: "text", required: true, min: 10, max: 10, pattern: "^\\d{4}-\\d{2}-\\d{2}$" },
      { name: "steps", type: "number", required: true, min: 0, max: 200000 },
      { name: "distance_m", type: "number", required: false, min: 0, max: 1000000 },
      { name: "active_kcal", type: "number", required: false, min: 0, max: 20000 },
      { name: "source", type: "select", required: false, maxSelect: 1, values: ["hc", "sensor", "manual"] },
      { name: "goal_at_time", type: "number", required: false, min: 0, max: 200000 },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_step_days_owner_date_uq ON step_days (owner, local_date)",
      "CREATE INDEX idx_step_days_sync ON step_days (owner, updated, id)",
    ],
  })
  app.save(collection)
}, (app) => {
  try {
    app.delete(app.findCollectionByNameOrId("step_days"))
  } catch (_) {}
})
