# QueueMate Demo Guide

1. Install JDK 17+ and open this folder in Command Prompt.
2. Start the central server with `run-server.bat`.
3. Start the standalone multi-customer client with `run-client.bat`.
4. Click **+ Add Customer** until three tabs exist. Enter Anika, Daksha, and Amulya; each tab is an independent TCP customer session.
5. Click **Get My Token** in each tab. The server should issue T001, T002, and T003 in request order.
6. Start the separate admin process with `run-admin.bat`.
7. Click **Call Next**. The Anika tab should show T001 as being served while all tabs receive a live state update.
8. Click **Complete Current**, then **Call Next**. Repeat for T002 and T003; use **Skip Current** to demonstrate the skipped state.
9. Click **Reset Queue**, confirm, and show that every customer tab receives the reset state and can request a new token.

The unified `run-demo.bat` flow remains available separately, but this three-process flow is the recommended Computer Networks presentation because the server, customer application, and admin application are visibly independent.

Expected output includes sequential tokens, FIFO service, synchronized waiting counts, and a clear called-token message. The customer tabs are independent TCP connections, not simulated in-process queue objects. Closing the unified window stops the server started by the demo script.

## Viva questions

1. **Why TCP?** It provides reliable, ordered delivery for queue commands and snapshots.
2. **What is the server's role?** It is the authoritative owner of queue state and broadcasts changes.
3. **How is concurrency handled?** Client sockets run on executor threads and queue mutations are synchronized.
4. **Why FIFO?** The first requester should receive service first, so an `ArrayDeque` is used.
5. **How do clients get live updates?** The server sends a state snapshot to all connected sockets after a mutation.
6. **What happens on disconnect?** The connection is removed and the server continues serving other clients.
7. **Why Base64 fields?** It safely carries names and messages containing spaces or delimiter characters.
8. **What is a limitation?** State is in memory and administrator access is trusted for this local educational demo.
