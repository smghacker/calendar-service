# 📅 Meetings Service

This service allows you to create meetings, track email delivery and RSVP status via webhooks and internal APIs. It supports integration with SendGrid and iCalendar replies.

## API Quickstart
---

### 🔧 Create a Meeting

```bash
curl -v -X POST http://localhost:8080/meetings \
  -H "Content-Type: application/json" \
  -d '{
    "subject": "Interview test219",
    "description": "Test calendar invite",
    "organizerEmail": "invites@taxassistant.pro",
    "startsAt": "2025-08-14T09:10:00Z",
    "endsAt": "2025-08-14T10:10:00Z",
    "participants": ["valeri.colov.test@gmail.com"]
  }'
```

---

### 📬 Send SendGrid Email Events

```bash
curl -X POST http://localhost:8080/sendgrid/events \
  -H "Content-Type: application/json" \
  -d '[
    {
      "email": "valeri.colov.test@gmail.com",
      "event": "processed",
      "sg_message_id": "abc123.sendgrid.net",
      "timestamp": 1723549200,
      "meetingId": "b8099b79-3479-43a9-846d-d5f0ae4855ae"
    },
    {
      "email": "valeri.colov.test@gmail.com",
      "event": "delivered",
      "sg_message_id": "def456.sendgrid.net",
      "timestamp": 1723549210,
      "meetingId": "b8099b79-3479-43a9-846d-d5f0ae4855ae"
    }
  ]'
```

---

### 📥 Send RSVP via MIME

> You must have a file named `rsvp-mime.txt` containing a MIME-formatted email with a `text/calendar` part.

```bash
curl -X POST http://localhost:8080/rsvp/webhook \
  -H "Content-Type: multipart/form-data" \
  -F "email=<rsvp-mime.txt"
```

---

### 🔎 Get Meeting Details (by UUID)

```bash
curl -v -X GET http://localhost:8080/meetings/meetings/b8099b79-3479-43a9-846d-d5f0ae4855ae
```

---

### 📊 Get Email Delivery Statuses

```bash
curl -v -X GET http://localhost:8080/api/email-status/b8099b79-3479-43a9-846d-d5f0ae4855ae
```
