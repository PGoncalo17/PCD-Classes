
# IscoT – Smart Home Message Broker

IscoT is a distributed home-automation simulator built for the *Programação Concorrente e Distribuída* (PCD) course, 2026/27. A central **server (message broker)** routes events between remote **sensors**, **deciders** and **actuators**, which connect over TCP sockets and exchange serialized Java objects.

All coordination mechanisms (event queue and countdown latch) are implemented from scratch, without the `java.util.concurrent` equivalents.

---

## Architecture

```
 Sensor ──SensorEvent──▶ Server ──SensorEvent──▶ Decider
                                                    │
 Actuator ◀──HighLevelOrderEvent── Server ◀─────────┘
    │
    └── ReceptionConfirmationMessage (OK / NOK) ──▶ Server
```

| Client type        | Publishes                        | Consumes                |
| ------------------ | -------------------------------- | ----------------------- |
| **Sensor**   | `SensorEvent`                  | –                      |
| **Decider**  | `HighLevelOrderEvent`          | `SensorEvent`         |
| **Actuator** | `ReceptionConfirmationMessage` | `HighLevelOrderEvent` |

Every client registers with a **type** and an **area**. Events are only delivered to clients of the right type in the same area.

The server separates events in two **topics**: the *sensor topic* (`SensorEvent`, consumed by deciders) and the *order topic* (`HighLevelOrderEvent`, consumed by actuators). Each topic has its own queue and routing thread.

**Areas:** `WC`, `KITCHEN`, `BEDROOM`, `LIVINGROOM`, `GARDEN`
**Types:** `SENSOR`, `DECIDER`, `ACTUATOR`


Inside the server, each client has a dedicated `DealWithClients` thread, and each topic has its own queue and routing thread:

```
 Sensor  ◀─socket─▶ DealWithClients ──▶ ┌──────────────┐ ──▶ DealWithClients ◀─socket─▶ Decider
                                        │ Sensor topic │
                                        └──────────────┘

 Decider ◀─socket─▶ DealWithClients ──▶ ┌──────────────┐ ──▶ DealWithClients ◀─socket─▶ Actuator
                                        │ Order topic  │
                                        └──────────────┘

 Each topic = EventQueue + routing thread + latch
```

---

## Project structure

```
src/iscot/
├── client/
│   ├── Client.java              # Base class: connection, registration, send/receive
│   ├── actuators/               # AirConditioning, Irrigation, Light, Ventilator
│   ├── deciders/                # TemperatureDecider, LightingDecider,
│   │                            # IrrigationDecider, VentilationDecider
│   ├── sensors/                 # TemperatureSensor, LightSensor,
│   │                            # HumiditySensor, GroundMoistureSensor
│   └── gui/                     # Swing components (icons, sensor controls)
├── enums/                       # Areas, Type, AirConditioningMode
├── events/                      # Event hierarchy + RegistrationEvent
│                                # + ReceptionConfirmationMessage
└── server/
    ├── Server.java              # Broker: accepts clients and forwards events to the right topic
    ├── Topic.java               # One topic: queue, routing thread, latch, confirmations
    ├── DealWithClients.java     # One dedicated thread per connected client
    ├── EventQueue.java          # Custom bounded circular queue (wait/notifyAll)
    └── ModifiedCountdownLatch.java  # Custom latch with timeout
```

---

## Requirements

- **Java 16 or later** (the code uses pattern matching for `instanceof`)
- A graphical environment (the sensors and actuators use Swing windows)

---

## Build

From the project root (the folder that contains `src/`):

```bash
javac -d bin $(find src -name "*.java")
```

> Recompile every time you change the code, and always before running from the terminal. `java -cp bin ...` only runs what is already in `bin`; it does not compile.

---

## Run

All commands are run from the project root. Start the server first.

### 1. Server

```bash
java -cp bin iscot.server.Server [PORT]
```

The port is optional and defaults to `8080`.

### 2. Clients

Every client takes the same three arguments:

```bash
java -cp bin <fully.qualified.ClassName> IP PORT AREA
```

`AREA` is one of `WC`, `KITCHEN`, `BEDROOM`, `LIVINGROOM`, `GARDEN` (case-insensitive).

| Role      | Class                                                                                                            |
| --------- | ---------------------------------------------------------------------------------------------------------------- |
| Sensors   | `iscot.client.sensors.TemperatureSensor`, `LightSensor`, `HumiditySensor`, `GroundMoistureSensor`        |
| Deciders  | `iscot.client.deciders.TemperatureDecider`, `LightingDecider`, `IrrigationDecider`, `VentilationDecider` |
| Actuators | `iscot.client.actuators.AirConditioning`, `Light`, `Ventilator`, `Irrigation`                            |

### Example: lighting in the living room

Open four terminals:

```bash
java -cp bin iscot.server.Server 8080
java -cp bin iscot.client.deciders.LightingDecider localhost 8080 LIVINGROOM
java -cp bin iscot.client.actuators.Light localhost 8080 LIVINGROOM
java -cp bin iscot.client.sensors.LightSensor localhost 8080 LIVINGROOM
```

Move the slider in the light sensor window: the decider reacts and the light actuator turns on or off.

---

## Automation rules

| Decider                | Input                        | Rule                                                                                                      | Order sent                    |
| ---------------------- | ---------------------------- | --------------------------------------------------------------------------------------------------------- | ----------------------------- |
| `LightingDecider`    | Light level (%)              | `< 35` → on, otherwise off                                                                             | Lights on / off               |
| `IrrigationDecider`  | Ground moisture (%)          | `< 40` → on, otherwise off                                                                             | Irrigation on / off           |
| `TemperatureDecider` | Temperature (°C)            | `< 20` → heating; `> 26` → cooling; `22–24` → off; otherwise → ventilation mode                | Air conditioning mode         |
| `VentilationDecider` | Humidity (%) and temperature | Humidity `> 70` → ventilator on, otherwise off. If the A/C is off, it is switched to ventilation mode. | Ventilator on / off, A/C mode |

---

## How the server works

1. **Registration.** A client connects and sends a `RegistrationEvent` with its type and area. The server generates a unique client id, builds a `deviceId` (e.g. `ACTUATOR_LIVINGROOM_3`) and replies with a `RegistrationEvent` carrying it. Registrations without type or area are refused.
2. **One thread per client.** Each client is handled by a `DealWithClients` thread. For deciders and actuators, an extra sender thread delivers events to the client.
3. **Topics.** Events are separated in two topics, each one a `Topic` object:

   - **Sensor topic:** `SensorEvent`s, consumed by the deciders.
   - **Order topic:** `HighLevelOrderEvent`s, consumed by the actuators.

   Each topic has its own bounded `EventQueue`, its own routing thread, its own subscribers, its own latch and its own pending confirmations, so a slow actuator never blocks the sensor readings. Publishing is blocked while a queue is full, and consuming is blocked while it is empty.
4. **Routing.** The routing thread of each topic takes the event at the head of its queue and selects the recipients among the topic's subscribers that are in the same area as the event. If nobody is interested, the event is discarded.
5. **Event lifecycle.** A `ModifiedCountdownLatch` is created with the number of recipients. The event is removed from the queue only when **all** recipients have answered, or when the **5-second timeout** expires. Only then does that topic move on to the next event. The other topic is not affected.
6. **Confirmations.** After processing an order, each actuator sends a `ReceptionConfirmationMessage`:

   ```json
   { "event": "evento-recebido", "deviceId": "ACTUATOR_LIVINGROOM_3", "status": "OK" }
   ```

   `OK` means the actuator executed the order. `NOK` means it did not (for example, the order was meant for a different type of actuator in the same area). Both count towards the latch.
7. **Disconnections.** If a client disconnects while an event is being processed, its topic counts it down so the queue never gets stuck.

---

## Action history

Every actuator window has a log that records each action it takes, together with a timestamp, from the moment the actuator was started.

---

## Concurrency notes

- `EventQueue`: circular buffer using `synchronized`, `wait()` and `notifyAll()`.
- `ModifiedCountdownLatch`: `countdown()` and `await(int waitPeriod)` with timed waiting.
- `Topic`: the shared state of each topic (subscribers, current recipients, pending confirmations, current latch) is guarded by the topic's monitor. Each topic has a single routing thread, which is the only consumer of its queue.
- `DealWithClients`: writes to each client's output stream are synchronized.

---

## Authors

Group BB: Luís Pacheco nº124790, Pedro Figueiredo nº129897.
