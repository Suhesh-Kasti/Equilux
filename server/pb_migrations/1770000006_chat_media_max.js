/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
  const collection = app.findCollectionByNameOrId("chat_messages")
  const field = collection.fields.getByName("ciphertext")
  field.max = 8000000
  app.save(collection)
}, (app) => {
  const collection = app.findCollectionByNameOrId("chat_messages")
  const field = collection.fields.getByName("ciphertext")
  field.max = 2000000
  app.save(collection)
})
