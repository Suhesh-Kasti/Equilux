/// <reference path="../pb_data/types.d.ts" />

const PARTICIPANT_RULE = '@request.auth.id != "" && (@request.auth.email = sender_email || @request.auth.email = recipient_email)'
const CREATE_RULE = '@request.auth.id != ""'
const UPDATE_RULE = '@request.auth.id != "" && recipient_email = @request.auth.email'
const DELETE_RULE = '@request.auth.id != "" && (@request.auth.email = sender_email || @request.auth.email = recipient_email)'

migrate((app) => {
  const users = app.findCollectionByNameOrId("users")
  const collection = new Collection({
    name: "chat_requests",
    type: "base",
    listRule: PARTICIPANT_RULE,
    viewRule: PARTICIPANT_RULE,
    createRule: CREATE_RULE,
    updateRule: UPDATE_RULE,
    deleteRule: DELETE_RULE,
    fields: [
      { name: "sender", type: "relation", required: true, collectionId: users.id, cascadeDelete: true, maxSelect: 1 },
      { name: "sender_email", type: "text", required: true, max: 320 },
      { name: "recipient_email", type: "text", required: true, max: 320 },
      { name: "status", type: "select", required: true, maxSelect: 1, values: ["pending", "accepted", "rejected"] },
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
      { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
    ],
    indexes: [
      "CREATE INDEX idx_chat_requests_recipient ON chat_requests (recipient_email, created)",
      "CREATE INDEX idx_chat_requests_sender ON chat_requests (sender_email, created)",
    ],
  })
  app.save(collection)
}, (app) => {
  try { app.delete(app.findCollectionByNameOrId("chat_requests")) } catch (_) {}
})
