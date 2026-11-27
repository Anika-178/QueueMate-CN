package queuemate;
import queuemate.server.*;
import queuemate.common.*;
import java.net.*;
import java.io.*;
import java.util.*;

public final class QueueMateTests {
    static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        testQueueManager();
        testSocketServer();
        System.out.println("ALL TESTS PASSED");
    }

    private static void testQueueManager() {
        QueueManager queue = new QueueManager();
        Token first = queue.request("A");
        Token second = queue.request("B");
        Token third = queue.request("C");
        check(first.id.equals("T001") && second.id.equals("T002") && third.id.equals("T003"), "sequential tokens");
        check(queue.request("A") == null, "duplicate active token rejected");
        check(queue.callNext().startsWith("Called T001"), "FIFO call");
        check(queue.callNext().contains("Complete or skip"), "second call blocked while serving");
        check(queue.complete().equals("Token completed."), "complete");
        check(queue.callNext().startsWith("Called T002"), "second FIFO token");
        check(queue.skip().equals("Token skipped."), "skip");
        check(queue.callNext().startsWith("Called T003"), "third FIFO token");
        check(queue.complete().equals("Token completed."), "third complete");
        check(queue.size() == 0 && queue.callNext().contains("no waiting"), "empty queue");
        queue.reset();
        check(queue.request("D").id.equals("T001"), "reset sequence");
    }

    private static void testSocketServer() throws Exception {
        QueueServer server = new QueueServer(0);
        Thread serverThread = new Thread(() -> { try { server.start(); } catch (IOException ignored) {} });
        serverThread.start();
        for (int i = 0; i < 40 && server.actualPort() == 0; i++) Thread.sleep(25);
        check(server.actualPort() > 0, "server startup");

        List<Socket> customers = new ArrayList<>();
        List<BufferedReader> readers = new ArrayList<>();
        List<PrintWriter> writers = new ArrayList<>();
        try {
            for (int i = 0; i < 3; i++) {
                Socket client = new Socket("127.0.0.1", server.actualPort());
                customers.add(client);
                BufferedReader reader = new BufferedReader(new InputStreamReader(client.getInputStream()));
                readers.add(reader);
                PrintWriter writer = new PrintWriter(client.getOutputStream(), true);
                writers.add(writer);
                writer.println("HELLO|CUSTOMER|" + Protocol.enc("C" + i));
                String initialState = readUntil(reader, "STATE|");
                check(initialState != null, "initial state");
                check(initialState.split("\\|", -1).length == 12, "updated STATE field count");
                writer.println("REQUEST_TOKEN");
                String tokenResponse = readUntil(reader, "TOKEN|");
                check(tokenResponse != null && tokenResponse.endsWith(String.format("T%03d", i + 1)), "socket token sequence");
            }
            check(server.manager().size() == 3, "multiple socket clients");

            String broadcastState = readUntil(readers.get(1), "STATE|");
            check(broadcastState != null && broadcastState.contains("T002~" + Protocol.enc("C1")), "customer name in queue state");

            writers.get(0).println("REQUEST_TOKEN");
            check(readUntil(readers.get(0), "ERROR|") != null, "socket duplicate rejection");
            writers.get(0).println("NOT_A_COMMAND");
            check(readUntil(readers.get(0), "ERROR|") != null, "invalid command response");

            Socket admin = new Socket("127.0.0.1", server.actualPort());
            try {
                BufferedReader adminReader = new BufferedReader(new InputStreamReader(admin.getInputStream()));
                PrintWriter adminWriter = new PrintWriter(admin.getOutputStream(), true);
                adminWriter.println("HELLO|ADMIN|" + Protocol.enc("Administrator"));
                check(readUntil(adminReader, "STATE|") != null, "admin connection");
                adminWriter.println("CALL_NEXT");
                check(readUntil(readers.get(0), "STATE|") != null, "customer broadcast");
                check(server.manager().state("").serving.equals("T001"), "FIFO server call");
                adminWriter.println("COMPLETE");
                check(readUntil(adminReader, "STATE|") != null, "complete broadcast");
                adminWriter.println("RESET");
                check(readUntil(readers.get(1), "STATE|") != null, "reset broadcast");
            } finally { admin.close(); }
        } finally {
            for (Socket customer : customers) customer.close();
            server.close();
            serverThread.join(1000);
        }
    }

    private static String readUntil(BufferedReader reader, String prefix) throws IOException {
        reader.ready();
        String line;
        while ((line = reader.readLine()) != null) if (line.startsWith(prefix)) return line;
        return null;
    }
}
