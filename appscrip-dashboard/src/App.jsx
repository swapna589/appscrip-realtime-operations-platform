
import { useCallback, useEffect, useState } from "react";
import { Client } from "@stomp/stompjs";
import "./App.css";

const API = import.meta.env.VITE_API_BASE_URL || "http://localhost:8090/api";

async function apiRequest(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    headers: {
      "Content-Type": "application/json",
      ...options.headers,
    },
    ...options,
  });

  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Request failed: ${response.status}`);
  }

  if (response.status === 204) return null;
  return response.json();
}

function App() {
  const [devices, setDevices] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [events, setEvents] = useState([]);
  const [connection, setConnection] = useState("CONNECTING");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadDashboard = useCallback(async () => {
    try {
      const [deviceData, incidentData, eventData] = await Promise.all([
        apiRequest("/devices"),
        apiRequest("/incidents"),
        apiRequest("/events/recent"),
      ]);

      setDevices(deviceData);
      setIncidents(incidentData);
      setEvents(eventData);
      setError("");
    } catch (err) {
      setError(err.message || "Unable to load dashboard data");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  useEffect(() => {
    const client = new Client({
      brokerURL: API.replace(/^http/, "ws").replace(/\/api$/, "/ws"),
      reconnectDelay: 5000,

      onConnect: () => {
        setConnection("CONNECTED");

        client.subscribe("/topic/events", (message) => {
          const event = JSON.parse(message.body);

          setEvents((previous) => [
            event,
            ...previous.filter(
              (item) => item.eventId !== event.eventId
            ),
          ].slice(0, 50));

          loadDashboard();
        });

        client.subscribe("/topic/incidents", (message) => {
          const incident = JSON.parse(message.body);

          setIncidents((previous) => {
            const updated = {
              ...incident,
              id: incident.incidentId,
            };

            const existing = previous.some(
              (item) => item.id === updated.id
            );

            if (existing) {
              return previous.map((item) =>
                item.id === updated.id ? updated : item
              );
            }

            return [updated, ...previous].slice(0, 50);
          });

          loadDashboard();
        });

        client.subscribe("/topic/devices", () => {
          loadDashboard();
        });

        // Reload stored data after WebSocket reconnects.
        loadDashboard();
      },

      onWebSocketClose: () => {
        setConnection("DISCONNECTED");
      },

      onWebSocketError: () => {
        setConnection("DISCONNECTED");
      },

      onStompError: () => {
        setConnection("DISCONNECTED");
      },
    });

    client.activate();

    return () => {
      client.deactivate();
    };
  }, [loadDashboard]);

  const updateIncident = async (id, action) => {
    try {
      setError("");

      await apiRequest(
        `/incidents/${id}/${action}?operator=admin`,
        { method: "PATCH" }
      );

      await loadDashboard();
    } catch (err) {
      setError(err.message || "Incident update failed");
    }
  };

  const onlineDevices = devices.filter(
    (device) => device.status === "ONLINE"
  ).length;

  const offlineDevices = devices.filter(
    (device) => device.status === "OFFLINE"
  ).length;

  const openIncidents = incidents.filter(
    (incident) => incident.status === "OPEN"
  ).length;

  const acknowledgedIncidents = incidents.filter(
    (incident) => incident.status === "ACKNOWLEDGED"
  ).length;

  return (
    <div className="app">
      <header className="topbar">
        <div>
          <h1>Appscrip Operations</h1>
          <p>Real-Time Device Monitoring Platform</p>
        </div>

        <div className={`connection ${connection.toLowerCase()}`}>
          <span className="connection-dot"></span>
          {connection}
        </div>
      </header>

      <main className="dashboard">
        {error && (
          <div className="error-message">
            {error}
            <button onClick={() => setError("")}>×</button>
          </div>
        )}

        <section className="stats-grid">
          <StatCard title="Total Devices" value={devices.length} color="blue" />
          <StatCard title="Online Devices" value={onlineDevices} color="green" />
          <StatCard title="Offline Devices" value={offlineDevices} color="red" />
          <StatCard title="Open Incidents" value={openIncidents} color="orange" />
          <StatCard title="Acknowledged" value={acknowledgedIncidents} color="purple" />
        </section>

        <section className="panel">
          <div className="panel-heading">
            <div>
              <h2>Device Monitoring</h2>
              <p>Registered devices and their current status</p>
            </div>
            <button className="refresh-button" onClick={loadDashboard}>
              Refresh
            </button>
          </div>

          {loading ? (
            <p className="empty">Loading devices...</p>
          ) : devices.length === 0 ? (
            <p className="empty">No devices registered yet.</p>
          ) : (
            <div className="table-wrapper">
              <table>
                <thead>
                  <tr>
                    <th>Device Code</th>
                    <th>Device Name</th>
                    <th>Location</th>
                    <th>Status</th>
                    <th>Last Contact</th>
                  </tr>
                </thead>
                <tbody>
                  {devices.map((device) => (
                    <tr key={device.id}>
                      <td>{device.deviceCode}</td>
                      <td>{device.deviceName}</td>
                      <td>{device.location}</td>
                      <td>
                        <span className={`status ${device.status?.toLowerCase()}`}>
                          {device.status}
                        </span>
                      </td>
                      <td>
                        {device.lastContactAt
                          ? new Date(device.lastContactAt).toLocaleString()
                          : "Never"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="two-columns">
          <div className="panel">
            <div className="panel-heading">
              <div>
                <h2>Live Event Stream</h2>
                <p>Latest events received from devices</p>
              </div>
              <span className="live-label">LIVE</span>
            </div>

            {events.length === 0 ? (
              <p className="empty">No events received yet.</p>
            ) : (
              <div className="event-list">
                {events.map((event) => (
                  <div className="event-item" key={event.eventId}>
                    <div>
                      <strong>{event.eventType}</strong>
                      <p>
                        {event.deviceCode} · {event.eventId}
                      </p>
                      <small>
                        {event.eventTimestamp
                          ? new Date(event.eventTimestamp).toLocaleString()
                          : ""}
                      </small>
                    </div>
                    <span className="status processed">
                      {event.processingStatus}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="panel">
            <div className="panel-heading">
              <div>
                <h2>Incident Overview</h2>
                <p>Recent alerts requiring attention</p>
              </div>
            </div>

            <div className="incident-summary">
              <div>
                <span>Open</span>
                <strong>{openIncidents}</strong>
              </div>
              <div>
                <span>Acknowledged</span>
                <strong>{acknowledgedIncidents}</strong>
              </div>
              <div>
                <span>Resolved</span>
                <strong>
                  {incidents.filter(
                    (item) => item.status === "RESOLVED"
                  ).length}
                </strong>
              </div>
            </div>
          </div>
        </section>

        <section className="panel">
          <div className="panel-heading">
            <div>
              <h2>Incident Management</h2>
              <p>Review, acknowledge and resolve incidents</p>
            </div>
          </div>

          {incidents.length === 0 ? (
            <p className="empty">No incidents available.</p>
          ) : (
            <div className="table-wrapper">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Device</th>
                    <th>Incident</th>
                    <th>Severity</th>
                    <th>Status</th>
                    <th>Opened At</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {incidents.map((incident) => (
                    <tr key={incident.id}>
                      <td>#{incident.id}</td>
                      <td>{incident.deviceCode}</td>
                      <td>
                        <strong>{incident.title}</strong>
                        <small>{incident.ruleName}</small>
                      </td>
                      <td>
                        <span className={`severity ${incident.severity?.toLowerCase()}`}>
                          {incident.severity}
                        </span>
                      </td>
                      <td>
                        <span className={`status ${incident.status?.toLowerCase()}`}>
                          {incident.status}
                        </span>
                      </td>
                      <td>
                        {incident.openedAt
                          ? new Date(incident.openedAt).toLocaleString()
                          : "-"}
                      </td>
                      <td>
                        <div className="actions">
                          {incident.status === "OPEN" && (
                            <button
                              className="ack-button"
                              onClick={() => updateIncident(incident.id, "acknowledge")}
                            >
                              Acknowledge
                            </button>
                          )}

                          {incident.status !== "RESOLVED" && (
                            <button
                              className="resolve-button"
                              onClick={() => updateIncident(incident.id, "resolve")}
                            >
                              Resolve
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </main>

      <footer>
        Appscrip Real-Time Operations Platform · Java Spring Boot · React · MySQL
      </footer>
    </div>
  );
}

function StatCard({ title, value, color }) {
  return (
    <div className={`stat-card ${color}`}>
      <p>{title}</p>
      <h2>{value}</h2>
    </div>
  );
}

export default App;
