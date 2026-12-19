# Appscrip Operations
## Real-Time Device Monitoring Platform

A real-time device monitoring application built using Java Spring Boot, React, MySQL and WebSocket communication.

The platform receives device events, evaluates configurable rules, creates incidents, tracks device connectivity and updates a live monitoring dashboard.

---

## 1. Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.2.1 |
| Database | MySQL 8 |
| Persistence | Spring Data JPA, Hibernate |
| Frontend | React.js, Vite |
| Live communication | WebSocket, STOMP |
| Device simulator | Java HttpClient |
| API testing | Postman |
| Health monitoring | Spring Boot Actuator |
| Build tool | Maven |

## 2. Architecture

The following diagram illustrates the overall architecture and communication flow between the device simulator, backend services, database and frontend dashboard.

```mermaid
flowchart TD
    SIM[Java Device Simulator]
    API[Spring Boot REST Controllers]
    ES[Event Service]
    DB[(MySQL Database)]
    RE[Rule Evaluation Service]
    IS[Incident Service]
    OM[Scheduled Offline Monitor]
    LS[Live Update Service]
    WS[STOMP WebSocket]
    UI[React Monitoring Dashboard]

    SIM -->|HTTP event ingestion| API
    API --> ES
    ES --> DB
    ES --> RE
    RE --> IS
    IS --> DB
    OM --> IS
    OM --> DB
    ES --> LS
    IS --> LS
    LS --> WS
    WS --> UI
    UI -->|REST API| API
```

### Event processing flow

1. The simulator sends an event with a device identifier, event ID, event type, timestamp and payload.
2. The backend validates the device and checks for duplicate events.
3. The event is stored in MySQL.
4. The rule evaluation service checks enabled rules.
5. Matching rules create or update incidents.
6. The backend publishes live updates to the React dashboard through WebSocket.

## 3. Main Features

- Device registration and status tracking.
- Event ingestion through REST APIs.
- Duplicate event detection.
- Event timestamp and server receipt timestamp tracking.
- Configurable temperature and event-type rules.
- Offline device monitoring.
- Incident creation, acknowledgement and resolution.
- Live dashboard updates without manual refresh.
- Device simulator with temporary disconnection, local buffering and event replay.
- Health endpoint using Spring Boot Actuator.

## 4. API Endpoints

### Device APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/devices` | Register a device |
| GET | `/api/devices` | List devices |
| GET | `/api/devices/{deviceCode}` | Get device details |
| PATCH | `/api/devices/{deviceCode}/status` | Update device status |

### Event APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/events/device/{deviceCode}` | Ingest a device event |
| GET | `/api/events/recent` | Retrieve recent events |

### Rule APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/rules` | Create a monitoring rule |
| GET | `/api/rules` | List rules |
| PATCH | `/api/rules/{id}/enabled?enabled=true` | Enable or disable a rule |

### Incident APIs

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/incidents` | List incidents |
| GET | `/api/incidents?status=OPEN` | Filter incidents by status |
| PATCH | `/api/incidents/{id}/acknowledge?operator=admin` | Acknowledge an incident |
| PATCH | `/api/incidents/{id}/resolve?operator=admin` | Resolve an incident |

### Health API

`GET http://localhost:8090/actuator/health`

Expected response:

```json
{
  "status": "UP"
}
```

## 5. WebSocket Communication

WebSocket endpoint:

`/ws`

Topics:

- `/topic/events` — live event updates.
- `/topic/incidents` — incident updates.
- `/topic/devices` — device status updates.

The React dashboard subscribes to these topics to display live changes.

## 6. Device Simulator

The Java simulator demonstrates device communication and temporary connectivity failures.

Supported operations:

1. Generate a normal temperature event.
2. Generate a high-temperature event.
3. Disconnect a device.
4. Reconnect and replay buffered events.
5. Resend an event to test duplicate detection.
6. Generate a burst of events.

The simulator buffers events in memory during disconnection and sends them after reconnection.

## 7. Reliability and Design Decisions

### Duplicate event handling
Each event uses a device identifier and event ID for duplicate detection. A database uniqueness constraint provides an additional safeguard.

### Out-of-order events
The original device event timestamp is stored separately from the server receipt timestamp. This allows delayed events to be identified.

### Offline monitoring
A scheduled backend task checks device contact times against enabled offline rules and creates incidents when the configured duration is exceeded.

### Persistence
Device information, events, rules, incidents and notification records are stored in MySQL. Data remains available after a backend restart.

### Notification handling
The current implementation stores in-app notification records. External email and SMS delivery are not implemented.

### Processing approach
Event processing is synchronous in the current implementation. A dedicated durable message queue is not included.

### Simulator buffering
The simulator uses an in-memory buffer. Buffered events are not preserved if the simulator process itself is terminated before replay.

## 8. Validation and Test Scenarios

The following scenarios were manually exercised during development:

| Scenario | Expected result |
|---|---|
| Register a device | Device stored successfully |
| Send a normal event | Event processed and displayed |
| Send a high-temperature event | Matching incident created |
| Send the same event again | Duplicate detected |
| Send an older event timestamp | Event accepted with receipt time recorded |
| Disconnect a device | Dashboard shows offline status |
| Reconnect a device | Buffered events replayed |
| Generate a burst | Multiple events received |
| Wait beyond offline threshold | Offline incident created |
| Acknowledge an incident | Incident status updated |
| Resolve an incident | Incident marked resolved |
| Restart backend | Previously stored data remains |
| Send malformed request | Request rejected with HTTP 400 |
| Check health endpoint | Health status reports UP |

Automated unit and integration test coverage should be maintained separately from these manual validation results.

## 9. Local Setup and Execution

### Prerequisites

- JDK 21
- MySQL 8
- IntelliJ IDEA
- Node.js and npm

### Database

Create the database:

```sql
CREATE DATABASE appscrip_ops;
```

Configure the MySQL URL, username and password in:

`src/main/resources/application.properties`

Do not commit real database credentials to a public repository.

### Backend

1. Open the backend project in IntelliJ.
2. Ensure Maven dependencies are loaded.
3. Run `OperationsApplication.java`.
4. Backend runs at:

`http://localhost:8090`

### Frontend

Open a terminal in the React frontend project:

```bash
npm install
npm run dev
```

Open:

`http://localhost:5173`

### Device simulator

Open the separate `device-simulator` project in IntelliJ and run its simulator main class.

Keep the backend running while using the simulator.

## 10. Deployment and Monitoring Notes

The current implementation is intended to run locally as a prototype.

For production deployment:

- Deploy the backend as a container or Java application.
- Host the React frontend using a static web server.
- Use a managed MySQL database with backups.
- Store credentials in environment variables or a secrets manager.
- Use HTTPS and secure WebSocket connections.
- Restrict Actuator health details to authorized operators.
- Monitor application logs, database health, API failures and event-processing latency.
- Add a durable message broker such as RabbitMQ or Kafka if asynchronous ingestion and backpressure are required.
- Consider a shared WebSocket broker when running multiple backend instances.
- Add retry and dead-letter handling for failed asynchronous processing.
- Configure database indexing, retention and capacity monitoring as event volume grows.

## 11. Current Limitations

- No external email or SMS notification integration.
- No durable message queue.
- Simulator buffering is in memory.
- No authentication or role-based authorization in the current prototype.
- High-volume load testing and horizontal scaling have not been completed.
- Automated test coverage is still to be added.

---

## 12. Conclusion

The project demonstrates device registration, event ingestion, configurable monitoring rules, incident management, offline detection, simulator-based reconnection and a live monitoring dashboard.

The implementation prioritizes a working, understandable system with persistent event and incident records, while documenting areas that would require additional infrastructure for production-scale operation.