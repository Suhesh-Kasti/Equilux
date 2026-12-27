/// <reference path="../pb_data/types.d.ts" />

migrate((app) => {
  const collection = app.findCollectionByNameOrId("chat_messages")
  collection.fields.add(new BoolField({ name: "delivered", required: false }))
  app.save(collection)
}, (app) => {
  const collection = app.findCollectionByNameOrId("chat_messages")
  collection.fields.removeByName("delivered")
  app.save(collection)
})
