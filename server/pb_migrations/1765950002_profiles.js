/// <reference path="../pb_data/types.d.ts" />

const SYNC_LIST_RULE = '@request.auth.id != "" && owner = @request.auth.id'
const SYNC_CREATE_RULE = '@request.auth.id != "" && @request.body.owner = @request.auth.id'
const SYNC_UPDATE_RULE = '@request.auth.id != "" && owner = @request.auth.id && (@request.body.owner:isset = false || @request.body.owner = @request.auth.id)'

function syncFields(usersId) {
  return [
    { name: "owner", type: "relation", required: true, collectionId: usersId, cascadeDelete: true, maxSelect: 1 },
    { name: "client_updated", type: "number", required: false, min: 0 },
    { name: "deleted", type: "bool", required: false },
    { name: "created", type: "autodate", onCreate: true, onUpdate: false },
    { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
  ]
}

migrate((app) => {
  const users = app.findCollectionByNameOrId("users")
  const collection = new Collection({
    name: "profiles",
    type: "base",
    listRule: SYNC_LIST_RULE,
    viewRule: SYNC_LIST_RULE,
    createRule: SYNC_CREATE_RULE,
    updateRule: SYNC_UPDATE_RULE,
    deleteRule: SYNC_LIST_RULE,
    fields: [
      ...syncFields(users.id),
      { name: "sex", type: "select", required: true, maxSelect: 1, values: ["male", "female", "unspecified"] },
      { name: "birth_date", type: "text", required: true, min: 10, max: 10, pattern: "^\\d{4}-\\d{2}-\\d{2}$" },
      { name: "height_cm", type: "number", required: true, min: 80, max: 260 },
      { name: "weight_kg", type: "number", required: true, min: 20, max: 400 },
      { name: "activity_level", type: "select", required: true, maxSelect: 1, values: ["sedentary", "light", "moderate", "very_active"] },
      { name: "goal", type: "select", required: true, maxSelect: 1, values: ["lose", "maintain", "gain"] },
      { name: "target_weight_kg", type: "number", required: false, min: 0, max: 400 },
      { name: "weekly_rate_kg", type: "number", required: false, min: 0, max: 2 },
      { name: "experience", type: "select", required: true, maxSelect: 1, values: ["beginner", "intermediate", "advanced"] },
      { name: "step_goal", type: "number", required: false, min: 0, max: 200000 },
      { name: "kcal_target", type: "number", required: false, min: 0, max: 20000 },
      { name: "protein_target_g", type: "number", required: false, min: 0, max: 2000 },
      { name: "carbs_target_g", type: "number", required: false, min: 0, max: 2000 },
      { name: "fat_target_g", type: "number", required: false, min: 0, max: 2000 },
      { name: "water_goal_ml", type: "number", required: false, min: 0, max: 10000 },
      { name: "units", type: "select", required: false, maxSelect: 1, values: ["metric", "imperial"] },
      { name: "targets_override", type: "json", required: false, maxSize: 65536 },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_profiles_owner_uq ON profiles (owner)",
      "CREATE INDEX idx_profiles_sync ON profiles (owner, updated, id)",
    ],
  })
  app.save(collection)
}, (app) => {
  try {
    app.delete(app.findCollectionByNameOrId("profiles"))
  } catch (_) {}
})
