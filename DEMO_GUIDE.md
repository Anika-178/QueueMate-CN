# QueueMate Demo Guide

1. Install JDK 17+ and open this folder in Command Prompt.
2. Run `run-demo.bat`. One unified window opens after the independent server accepts TCP connections.
3. Use **Customer Dashboard** in the top navigation. The first customer tab is already present; use **+ Demo Customer** twice to create two more independent customer sessions.
4. In each tab, enter a distinct name and click **Get My Token**. Each tab connects through its own TCP socket.
5. Switch to **Admin Dashboard**. Show that the waiting list contains the three tokens in request order.
6. Click **Call Next**. The first customer's Now Serving indicator and live status update.
7. Click **Complete Current**, then **Call Next**. Repeat with **Skip Current** for another token.
8. Click **Reset Queue**, confirm, then switch through the customer tabs to show every session received the reset and can request a new token.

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
