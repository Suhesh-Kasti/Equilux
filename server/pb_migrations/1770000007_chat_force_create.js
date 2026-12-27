/// <reference path="../pb_data/types.d.ts" />

const OPEN_AUTH = '@request.auth.id != ""'
const KEYS_RULE = '@request.auth.id != "" && @request.body.owner = @request.auth.id && @request.body.owner_email = @request.auth.email'
const MESSAGES_RULE = '@request.auth.id != "" && @request.body.sender = @request.auth.id && @request.body.sender_email = @request.auth.email'

migrate((app) => {
  const keys = app.findCollectionByNameOrId("chat_keys")
  keys.createRule = OPEN_AUTH
  app.save(keys)
  const messages = app.findCollectionByNameOrId("chat_messages")
  messages.createRule = OPEN_AUTH
  app.save(messages)
}, (app) => {
  const keys = app.findCollectionByNameOrId("chat_keys")
  keys.createRule = KEYS_RULE
  app.save(keys)
  const messages = app.findCollectionByNameOrId("chat_messages")
  messages.createRule = MESSAGES_RULE
  app.save(messages)
})
