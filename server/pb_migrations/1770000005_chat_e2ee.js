/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
  const users = app.findCollectionByNameOrId("users")
  const keys = new Collection({
    name: "chat_keys",
    type: "base",
    listRule: '@request.auth.id != ""',
    viewRule: '@request.auth.id != ""',
    createRule: '@request.auth.id != "" && @request.body.owner = @request.auth.id && @request.body.owner_email = @request.auth.email',
    updateRule: '@request.auth.id != "" && owner = @request.auth.id && (@request.body.owner:isset = false || @request.body.owner = @request.auth.id)',
    deleteRule: '@request.auth.id != "" && owner = @request.auth.id',
    fields: [
      { name: "owner", type: "relation", required: true, collectionId: users.id, cascadeDelete: true, maxSelect: 1 },
      { name: "owner_email", type: "text", required: true, max: 320 },
      { name: "public_key", type: "text", required: true, max: 4096 },
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
      { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_chat_keys_owner_uq ON chat_keys (owner)",
      "CREATE INDEX idx_chat_keys_email ON chat_keys (owner_email)",
    ],
  })
  app.save(keys)
  const messages = new Collection({
    name: "chat_messages",
    type: "base",
    listRule: '@request.auth.id != "" && (@request.auth.email = sender_email || @request.auth.email = recipient_email)',
    viewRule: '@request.auth.id != "" && (@request.auth.email = sender_email || @request.auth.email = recipient_email)',
    createRule: '@request.auth.id != "" && @request.body.sender = @request.auth.id && @request.body.sender_email = @request.auth.email',
    updateRule: '@request.auth.id != "" && (sender = @request.auth.id || recipient_email = @request.auth.email)',
    deleteRule: '@request.auth.id != "" && (sender = @request.auth.id || recipient_email = @request.auth.email)',
    fields: [
      { name: "sender", type: "relation", required: true, collectionId: users.id, cascadeDelete: true, maxSelect: 1 },
      { name: "sender_email", type: "text", required: true, max: 320 },
      { name: "recipient_email", type: "text", required: true, max: 320 },
      { name: "ciphertext", type: "text", required: true, max: 2000000 },
      { name: "iv", type: "text", required: true, max: 64 },
      { name: "scheduled_at", type: "number", required: false, min: 0 },
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
      { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
    ],
    indexes: [
      "CREATE INDEX idx_chat_messages_recipient ON chat_messages (recipient_email, created)",
      "CREATE INDEX idx_chat_messages_sender ON chat_messages (sender_email, created)",
    ],
  })
  app.save(messages)
}, (app) => {
  try { app.delete(app.findCollectionByNameOrId("chat_messages")) } catch (_) {}
  try { app.delete(app.findCollectionByNameOrId("chat_keys")) } catch (_) {}
})
