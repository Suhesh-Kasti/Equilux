/// <reference path="../pb_data/types.d.ts" />

onRecordCreateRequest((e) => {
  const auth = e.auth
  if (auth) {
    e.record.set("owner", auth.id)
    e.record.set("owner_email", auth.getString("email"))
  }
  e.next()
}, "chat_keys")

onRecordCreateRequest((e) => {
  const auth = e.auth
  if (auth) {
    e.record.set("sender", auth.id)
    e.record.set("sender_email", auth.getString("email"))
    e.record.set("status", "pending")
  }
  e.next()
}, "chat_requests")

onRecordCreateRequest((e) => {
  const auth = e.auth
  if (auth) {
    const me = auth.getString("email")
    e.record.set("sender", auth.id)
    e.record.set("sender_email", me)
    e.record.set("delivered", false)
    const recipient = e.record.getString("recipient_email")
    if (!recipient || recipient === me) {
      throw new BadRequestError("Invalid chat recipient")
    }
    const accepted = $app.findFirstRecordByFilter(
      "chat_requests",
      "status = 'accepted' && ((sender_email = {:me} && recipient_email = {:peer}) || (sender_email = {:peer} && recipient_email = {:me}))",
      { me: me, peer: recipient }
    )
    if (!accepted) {
      throw new BadRequestError("Chat request not accepted")
    }
  }
  e.next()
}, "chat_messages")
