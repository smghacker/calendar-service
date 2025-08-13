# 📅 Meetings Service

This service allows you to create meetings, track email delivery and RSVP status via webhooks and internal APIs. It supports integration with SendGrid and iCalendar replies.

---
## Architecture
![img.png](img.png)
The service is split into two parts:
1. meeting-app-api - responsible for serving the requests and scheduling tasks to RabbitMQ
2. meeting-app-worker - responsible for business logic of webhooks and for consumption from RabbitMQ
3. prometheus - fully working gathering metrics
4. RabbitMQ - holds different queues fully working
5. sendgrid mock - WireMock instance for local testing
6. pg-db - postgresql
![img_1.png](img_1.png)
7. Grafana - is there but dashboard is not working :(
---

## 🚀 Local Development Setup (Docker Compose)

You can run the full system locally using the provided `docker-compose.yml`. This includes:

- PostgreSQL (DB)
- RabbitMQ (queue for RSVP events and sendgrid events(Processed, Delivered Bounce, etc))
- WireMock (mock SendGrid)
- Prometheus & Grafana (monitoring)
- Spring Boot App

### ✅ Steps to Run

1. Clone the repo and go to the project root:

```bash
git clone https://github.com/smghacker/meeting-invite-service.git
cd meetings-service
```

2. Build and start the stack:

```bash
docker compose build
docker compose up -d
```

3. Access services:

| Service       | URL                        |
|---------------|----------------------------|
| App (API)     | http://localhost:8080      |
| WireMock UI   | http://localhost:8089      |
| RabbitMQ UI   | http://localhost:15672     |
| Prometheus    | http://localhost:9090      |
| Grafana       | http://localhost:3000      |

> Grafana credentials: `admin` / `admin`
> 
> RabbitMQ credentials: `guest` / `guest`

---

### 🔁 Services Defined in Compose

```yaml
- db:         PostgreSQL 16 with `meetings` DB
- rabbitmq:   With management plugin
- sendgrid-mock: WireMock stub server running on 8443/8089
- prometheus & grafana: Monitoring stack
- app:        Spring Boot meeting service (port 8080)
```

The app will wait until Postgres and WireMock are ready before starting.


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
## TODO
1. multiple threads consuming from rabbit - now it is a single consumer
2. Shutdown Hooks
3. On Deferred may be retry
4. Signed rsvps and sendgrid events
5. Profiling - async-profiler
6. some load test script maybe k6 or something like this

