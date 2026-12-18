/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
  const users = app.findCollectionByNameOrId("users")
  if (users.fields.fieldNames().indexOf("google_sub") === -1) {
    users.fields.add(new TextField({ name: "google_sub", required: false, max: 255 }))
  }
  const googleIndex = "CREATE UNIQUE INDEX idx_users_google_sub ON users (google_sub) WHERE google_sub != ''"
  const indexes = users.indexes || []
  if (indexes.indexOf(googleIndex) === -1) indexes.push(googleIndex)
  users.indexes = indexes
  users.createRule = null
  users.listRule = "id = @request.auth.id"
  users.viewRule = "id = @request.auth.id"
  users.updateRule = "id = @request.auth.id"
  users.deleteRule = "id = @request.auth.id"
  app.save(users)
}, (app) => {
  const users = app.findCollectionByNameOrId("users")
  users.indexes = (users.indexes || []).filter((idx) => idx.indexOf("idx_users_google_sub") === -1)
  if (users.fields.fieldNames().indexOf("google_sub") !== -1) users.fields.removeByName("google_sub")
  app.save(users)
})
