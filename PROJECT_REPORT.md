# QueueMate — Real-Time Virtual Token and Queue Management System

## Abstract

QueueMate is a Java 17 TCP client-server application for virtual queue management. Customers obtain digital tokens from Swing clients while an administrator calls, completes, or skips tokens through a separate dashboard. The server maintains synchronized FIFO state and broadcasts snapshots to connected clients.

## Introduction and problem statement

Physical queues waste time and make service progress difficult to observe. QueueMate demonstrates how reliable TCP communication can coordinate a shared service queue for offices, hospitals, banks, or college counters.

## Objectives

The project provides real socket communication, concurrent clients, sequential tokens, FIFO service, administrator controls, live updates, clear desktop interfaces, and a reproducible local demonstration.

## Existing versus proposed system

The existing physical process requires customers to stand near a counter and depend on verbal announcements. The proposed system issues virtual tokens and distributes queue state over TCP while retaining a simple administrator workflow.

## System architecture and modules

The central server contains `QueueServer` and synchronized `QueueManager`. Shared protocol and state types are in `common`. `TcpClient` provides background socket reading. `UnifiedMain` presents Admin Dashboard and Customer Dashboard views in one `CardLayout` JFrame while retaining one independent TCP client session for the admin and one for every customer tab. `AdminMain` and `CustomerMain` remain available as separate Swing launch targets. `QueueMateTests` covers queue logic and socket connections.

## TCP communication

Each client opens a TCP socket to port 5050 and sends a `HELLO` line. Commands such as `REQUEST_TOKEN`, `CALL_NEXT`, `COMPLETE`, `SKIP`, and `RESET` are newline-delimited. After connection and every valid mutation, the server sends `STATE` snapshots to all clients. Base64 encoding protects delimiter-sensitive text fields.

## TCP Socket Operations — CN Lab 5 Mapping

QueueMate implements the required TCP sequence using Java standard-library abstractions. `QueueServer.start()` calls `new ServerSocket(port)`, which performs server socket creation, binding, and listening; the same method calls `accept()` for each client. `Connection.run()` reads the initial `HELLO` and subsequent commands with `BufferedReader.readLine()`, while `Connection.send()` writes responses with `PrintWriter.println()`. On the client, `TcpClient.connect()` creates a `Socket`, calls `connect()`, and writes the `HELLO` line; `readLoop()` continuously reads server lines in a background thread. The JVM and operating system perform the TCP three-way handshake internally during `Socket.connect()`; the application does not manually construct handshake packets. Each accepted socket receives its own executor task, so multiple clients can communicate concurrently while synchronized queue methods preserve FIFO state. The filename-based TCP file-transfer exercise is separate from QueueMate's queue-management requirements and is intentionally not included.

The implementation mapping is: server `socket/bind/listen` → `new ServerSocket(port)`; server `accept` → `ServerSocket.accept()`; server `read/write` → buffered streams and `PrintWriter`; client `socket/connect` → `new Socket()` plus `connect()`; client `write/read` → `PrintWriter.println()` plus the background `BufferedReader`. The exact source references are maintained in the README and can be regenerated with the final source line numbers after edits.

## FIFO algorithm and implementation

Waiting tokens are appended to an `ArrayDeque`; calling removes the head. A synchronized manager prevents duplicate or overlapping operations. A current token must be completed or skipped before another can be called. Token statuses are WAITING, CALLED, COMPLETED, or SKIPPED.

## Testing and results

The included standard-Java test program checks sequential numbering, FIFO order, complete/skip behavior, empty-queue handling, reset numbering, initial socket snapshots, and three connected customer clients. Run `run-tests.bat`; the result is reported by the program itself and should be recorded from the local execution rather than assumed.

## Advantages, limitations, and future enhancements

Advantages include a small dependency-free codebase, visible TCP networking, live updates, and a clear demo. Limitations are in-memory state, trusted administration, localhost configuration, and no TLS. Future work could add authentication, TLS, persistence, multiple service counters, remote deployment, and audit history.

## Conclusion

QueueMate is a compact, demonstrable example of Java TCP socket programming combined with thread-safe queue management and Swing user interfaces.
