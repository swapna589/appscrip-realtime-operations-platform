
package com.appscrip.simulator;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;
import java.util.regex.Pattern;

public class DeviceSimulator {

    private static final String BASE_URL = "http://localhost:8090";
    private static final String DEVICE_CODE = "DEVICE-001";

    private static final HttpClient httpClient =
            HttpClient.newHttpClient();

    private static final Scanner scanner = new Scanner(System.in);

    private static final List<String> offlineBuffer = new ArrayList<>();

    private static String lastSentEvent = null;

    private static boolean connected = false;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public static void main(String[] args) {

        initializeConnectionState();

        System.out.println("======================================");
        System.out.println("   APPSCRIP DEVICE SIMULATOR");
        System.out.println("======================================");
        System.out.println("Device       : " + DEVICE_CODE);
        System.out.println("Backend URL  : " + BASE_URL);
        System.out.println("Initial state: " +
                (connected ? "CONNECTED" : "DISCONNECTED"));

        while (true) {

            displayMenu();

            System.out.print("Choose an option: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {

                case "1" -> generateEvent(45, "TEMPERATURE_READING");

                case "2" -> generateEvent(95, "TEMPERATURE_READING");

                case "3" -> disconnectDevice();

                case "4" -> reconnectDevice();

                case "5" -> resendLastEvent();

                case "6" -> generateBurst();

                case "0" -> {
                    System.out.println("Simulator stopped.");
                    return;
                }

                default -> System.out.println("Invalid option. Try again.");
            }
        }
    }

    private static void initializeConnectionState() {

        System.out.println("Checking device status with backend...");

        try {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            BASE_URL + "/api/devices/" + DEVICE_CODE
                    ))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 200) {

                connected = Pattern.compile(
                        "\"status\"\\s*:\\s*\"ONLINE\""
                ).matcher(response.body()).find();

                System.out.println(
                        "Backend device status: " +
                                (connected ? "ONLINE" : "OFFLINE")
                );

            } else {

                connected = false;

                System.out.println(
                        "Could not read device status. HTTP " +
                                response.statusCode()
                );
            }

        } catch (Exception exception) {

            connected = false;

            System.out.println(
                    "Could not connect to backend: " + exception.getMessage()
            );
        }
    }

    private static void displayMenu() {

        System.out.println();
        System.out.println("--------------------------------------");
        System.out.println("Device status: " +
                (connected ? "CONNECTED" : "DISCONNECTED"));

        System.out.println("Buffered events: " + offlineBuffer.size());

        System.out.println("--------------------------------------");
        System.out.println("1. Generate normal temperature event");
        System.out.println("2. Generate high temperature event");
        System.out.println("3. Disconnect device");
        System.out.println("4. Reconnect and replay buffered events");
        System.out.println("5. Resend last event (duplicate test)");
        System.out.println("6. Generate 5 events (burst test)");
        System.out.println("0. Exit");
        System.out.println("--------------------------------------");
    }

    private static void generateEvent(int temperature, String eventType) {

        String eventId = "SIM-" +
                UUID.randomUUID().toString().substring(0, 8);

        String eventTimestamp =
                LocalDateTime.now().format(FORMATTER);

        String json = """
                {
                  "eventId": "%s",
                  "eventType": "%s",
                  "eventTimestamp": "%s",
                  "payload": {
                    "temperature": %d,
                    "unit": "C"
                  }
                }
                """.formatted(
                eventId,
                eventType,
                eventTimestamp,
                temperature
        );

        System.out.println();
        System.out.println("Generated event: " + eventId);
        System.out.println("Temperature: " + temperature + " C");

        if (connected) {

            boolean success = sendEvent(json);

            if (success) {
                lastSentEvent = json;
            }

        } else {

            offlineBuffer.add(json);

            System.out.println(
                    "Device is disconnected. Event added to local buffer."
            );
        }
    }

    private static boolean sendEvent(String json) {

        try {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            BASE_URL + "/api/events/device/" + DEVICE_CODE
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("Backend response: " +
                    response.statusCode());

            System.out.println("Response body: " +
                    response.body());

            if (response.statusCode() >= 200 &&
                    response.statusCode() < 300) {

                System.out.println("Event delivered successfully.");
                return true;
            }

            System.out.println("Backend rejected the event.");
            return false;

        } catch (Exception exception) {

            System.out.println("Could not deliver event!");
            System.out.println("Error details: " + exception);

            return false;
        }
    }

    private static void disconnectDevice() {

        if (!connected) {
            System.out.println("Device is already disconnected.");
            return;
        }

        System.out.println("Notifying backend about disconnection...");

        if (sendDeviceStatus("OFFLINE")) {

            connected = false;

            System.out.println("DEVICE DISCONNECTED");
            System.out.println("Backend status: OFFLINE");
            System.out.println("New events will be buffered locally.");

        } else {

            System.out.println("Disconnection notification failed.");
            System.out.println("Device remains CONNECTED.");
        }
    }

    private static void reconnectDevice() {

        if (connected) {
            System.out.println("Device is already connected.");
            return;
        }

        System.out.println("Notifying backend about reconnection...");

        if (!sendDeviceStatus("ONLINE")) {
            System.out.println("Reconnection notification failed.");
            System.out.println("Buffered events are retained.");
            return;
        }

        connected = true;

        System.out.println("DEVICE RECONNECTED");
        System.out.println("Backend status: ONLINE");

        if (offlineBuffer.isEmpty()) {
            System.out.println("No buffered events to replay.");
            return;
        }

        System.out.println(
                "Replaying " + offlineBuffer.size() + " buffered events..."
        );

        List<String> failedEvents = new ArrayList<>();
        int successfulEvents = 0;

        for (String event : offlineBuffer) {

            boolean success = sendEvent(event);

            if (success) {
                lastSentEvent = event;
                successfulEvents++;
            } else {
                failedEvents.add(event);
            }
        }

        offlineBuffer.clear();
        offlineBuffer.addAll(failedEvents);

        System.out.println();
        System.out.println("Replay completed.");
        System.out.println("Successfully delivered: " + successfulEvents);
        System.out.println("Events still buffered: " + offlineBuffer.size());
    }

    private static void resendLastEvent() {

        if (lastSentEvent == null) {
            System.out.println(
                    "No successfully delivered event is available to resend."
            );
            return;
        }

        if (!connected) {
            System.out.println(
                    "Reconnect the device before testing duplicate delivery."
            );
            return;
        }

        System.out.println("Sending the same event again...");
        System.out.println("The backend should identify it as a duplicate.");

        sendEvent(lastSentEvent);
    }

    private static void generateBurst() {

        System.out.println("Generating 5 device events...");

        for (int i = 1; i <= 5; i++) {

            int temperature = (i == 5) ? 95 : 40 + i * 2;

            generateEvent(temperature, "TEMPERATURE_READING");
        }

        System.out.println("Burst generation completed.");
    }

    private static boolean sendDeviceStatus(String status) {

        try {

            String json = """
                    {
                      "status": "%s"
                    }
                    """.formatted(status);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            BASE_URL + "/api/devices/" +
                                    DEVICE_CODE + "/status"
                    ))
                    .header("Content-Type", "application/json")
                    .method(
                            "PATCH",
                            HttpRequest.BodyPublishers.ofString(json)
                    )
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println(
                    "Device status response: " + response.statusCode()
            );

            System.out.println(response.body());

            return response.statusCode() >= 200 &&
                    response.statusCode() < 300;

        } catch (Exception exception) {

            System.out.println(
                    "Could not update device status: " + exception
            );

            return false;
        }
    }
}
