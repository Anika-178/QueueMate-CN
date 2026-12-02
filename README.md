# QueueMate-CN

QueueMate is a Java 17 desktop mini-project that demonstrates a real-time virtual queue over TCP sockets. A central `ServerSocket` owns the FIFO queue; administrator and customer Swing applications communicate with it using newline-delimited messages.

Suggested repository description: **A real-time virtual queue management system built using Java TCP Socket Programming, featuring FIFO token management, multiple client sessions, live queue synchronization, and a unified Swing desktop interface.**

## Features

- Multiple concurrent TCP clients on localhost port 5050
- Sequential tokens (`T001`, `T002`, ...), FIFO calling, complete, skip, and reset
- Real-time queue snapshots broadcast to every connected client
- Admin dashboard with counters, waiting list, actions, connection status, and activity feedback
- Customer dashboard with token, position, people ahead, waiting count, and called notification
- In-memory state only; no frameworks, database, or internet connection required

## Requirements

Install a JDK 17 or newer and ensure `java` and `javac` are available on PATH. The included `.bat` files are intended for Windows 10/11; the Java sources are IDE-friendly for VS Code and IntelliJ IDEA.

## Build and run

From this directory in Command Prompt:

```bat
build.bat
run-server.bat
run-admin.bat
run-client.bat
```

For the complete demonstration, run `run-demo.bat`. It builds, starts a background server only when port 5050 is free, then opens one unified `QueueMate — Virtual Queue Management System` window. Use the top navigation to switch between Admin and Customer Dashboard. In Customer Dashboard, use **+ Demo Customer** to create multiple independent customer tabs; each tab owns its own TCP socket session and identity. Give each customer a different name and select **Get My Token**. In the admin view use **Call Next**, then **Complete Current** or **Skip Current**. Closing the unified application stops the demo-started server without stopping a pre-existing server.

Automated checks:

```bat
run-tests.bat
verify-all.bat
```

`verify-all.bat` checks for Java 17 and `javac` 17, compiles the complete source tree, then runs the automated socket tests. It stops with a nonzero exit code and an explanatory message if either prerequisite or verification step fails.

## Architecture and protocol

`QueueServer` accepts sockets and assigns each connection to an executor thread. `QueueManager` synchronizes all queue mutations and is the single authoritative state holder. `TcpClient` uses a background reader thread, so Swing's Event Dispatch Thread never performs network I/O. `UnifiedMain` composes the admin view and multiple customer views in one Swing `JFrame` using `CardLayout`; the admin and every customer tab still use independent `TcpClient` instances. `AdminMain` and `CustomerMain` remain available as separate-process launch targets. State messages are newline-delimited and fields are separated by `|`; customer names and messages use URL-safe Base64 encoding. Production deployment would additionally require authentication, authorization, TLS encryption, persistence, and audit logging.

## TCP Socket Operations — CN Lab 5 Mapping

QueueMate already satisfies the TCP client-server diagram. The C-style operations are implemented by Java's standard socket APIs as follows:

| Diagram operation | QueueMate Java equivalent | Source reference |
|---|---|---|
| Server `socket()` + `bind()` + `listen()` | `new ServerSocket(port)` creates, binds, and listens | `src/main/java/queuemate/server/QueueServer.java`, `start()` line 15 |
| Server `accept()` | `socket.accept()` | `QueueServer.java`, `start()` line 15 |
| Server `read()` | `BufferedReader.readLine()` reads `HELLO` and commands | `QueueServer.java`, `Connection.run()` lines 26 and 38 |
| Server `write()` | `PrintWriter.println()` through `send()` | `QueueServer.java`, `Connection.send()` line 20 |
| Client `socket()` + `connect()` | `new Socket()` and `socket.connect(...)` | `src/main/java/queuemate/client/TcpClient.java`, `connect()` line 7 |
| Client `write()` | `PrintWriter.println()` for `HELLO` and commands | `TcpClient.java`, `connect()` and `command()` lines 7 and 16 |
| Client `read()` | Background `BufferedReader.readLine()` | `TcpClient.java`, `readLoop()` line 8 |

The server sequence is: create/listen, accept a connection, read `HELLO` and commands, process FIFO state, then write `TOKEN`, `RESULT`, `ERROR`, and `STATE` responses. The client sequence is: create/connect, write `HELLO` or a command, then read and parse the response on a background thread. The Java runtime and operating system perform the TCP three-way handshake internally during `Socket.connect()`; QueueMate does not manually implement SYN, SYN-ACK, or ACK packets. Multiple clients are handled by an executor-backed `Connection` per accepted socket, while synchronized queue methods preserve one authoritative FIFO state. TCP provides reliable, ordered, connection-oriented delivery. File transfer is a separate filename-based lab exercise and is intentionally not part of QueueMate's queue-management use case.

## Project structure

```text
src/main/java/queuemate/
  app/       UnifiedMain (single-window CardLayout application)
  admin/     Standalone admin dashboard
  client/    TCP client and shared Swing styling
  common/    Protocol and queue-state models
  customer/  Standalone customer dashboard
  server/    ServerSocket server and FIFO queue manager
src/test/java/queuemate/QueueMateTests.java
build.bat  verify-all.bat  run-demo.bat  run-server.bat
```

## Queue algorithm

New tokens are appended to an `ArrayDeque`. `CALL_NEXT` removes its head and marks it `CALLED`; a second call is rejected until the current token is completed or skipped. Completion and skip increment separate counters. Reset clears all active/history state and restarts numbering at `T001`.

## Troubleshooting

- If the client says the server is unavailable, run `run-server.bat` first.
- If port 5050 is occupied, stop the existing process or change the port in `ServerMain` and the client launch classes consistently.
- If `javac` is not found, install JDK 17 and update PATH.
- Reset invalidates all current tokens by design.

## Screenshots

No screenshots are bundled because visual capture is environment-specific. The Swing layouts target a 1366×768 laptop and use ivory, charcoal, burgundy, terracotta, beige, and white.

## GitHub readiness

The project contains source, tests, documentation, Windows scripts, and a `.gitignore`. Generated `build/` output, compiled classes, IDE settings, logs, and machine-specific files are excluded. Git is required to create commits; GitHub CLI authentication is optional but not bundled with the project.

## Known limitations

State is lost when the server exits; the demo trusts administrator connections; there is no authentication, encryption, persistence, remote-host configuration UI, or production-grade logging.
