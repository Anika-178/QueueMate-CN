package queuemate.client;

import queuemate.common.*;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public final class TcpClient implements AutoCloseable {
    private Socket socket;
    private PrintWriter out;
    private Thread reader;
    private Consumer<QueueState> stateListener = state -> { };
    private Consumer<String> eventListener = message -> { };
    private String myToken = "";
    private volatile boolean connected;

    public void connect(String host, int port, String role, String name,
                        Consumer<QueueState> states, Consumer<String> events)
            throws IOException {
        stateListener = states;
        eventListener = events;

        // CLIENT: socket()
        // Creates a new TCP client socket using Java's Socket class.
        // This socket is the endpoint for communication with QueueMate's server.
        socket = new Socket();--------------------------------------------------------------------------

        // CLIENT: connect()
        // Establishes a TCP connection using the server IP address and port.
        // The 3000 ms timeout prevents waiting indefinitely for a connection.
        // TCP connection establishment is handled by the operating system.
        socket.connect(new InetSocketAddress(host, port), 3000);---------------------------------------------------

        out = new PrintWriter(
                new BufferedWriter(new OutputStreamWriter(socket.getOutputStream())),
                true);

        // CLIENT: write() - HELLO Message
        // Sends the client's role and encoded name to the server.
        // PrintWriter.println() transmits a newline-terminated TCP message.
        out.println(Protocol.join("HELLO", role, Protocol.enc(name)));-------------------------------------------------
        connected = true;

        reader = new Thread(this::readLoop, "QueueMate-network");
        reader.setDaemon(true);
        reader.start();
    }

    private void readLoop() {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream()))) {
            // CLIENT: read()
            // Continuously receives newline-terminated messages from the server.
            // BufferedReader.readLine() reads token responses and queue updates.
            // A background thread processes messages without freezing the Swing UI.
            String message;
            while ((message = in.readLine()) != null) {------------------------------------------------------------
                parse(message);
            }
        } catch (Exception e) {
            eventListener.accept("Disconnected from server.");
        } finally {
            connected = false;
        }
    }

    private void parse(String message) {
        String[] fields = message.split("\\|", -1);
        try {
            switch (fields[0]) {
                case "STATE":
                    stateListener.accept(parseState(fields));
                    break;
                case "TOKEN":
                    if (fields.length != 2) {
                        throw new IllegalArgumentException("Invalid TOKEN message");
                    }
                    myToken = fields[1];
                    eventListener.accept("Your token is " + myToken + ".");
                    break;
                case "RESULT":
                    if (fields.length != 2) {
                        throw new IllegalArgumentException("Invalid RESULT message");
                    }
                    eventListener.accept(Protocol.dec(fields[1]));
                    break;
                case "ERROR":
                    String error = fields.length > 1
                            ? decodeError(String.join("|", Arrays.copyOfRange(fields, 1, fields.length)))
                            : "The server rejected that operation.";
                    eventListener.accept(error);
                    break;
            }
        } catch (Exception e) {
            eventListener.accept("Received an invalid server message.");
        }
    }

    private QueueState parseState(String[] fields) {
        if (fields.length == 11) {
            List<String> queue = fields[5].isBlank()
                    ? List.of() : Arrays.asList(fields[5].split(","));
            myToken = fields[6];
            return new QueueState(fields[1], Integer.parseInt(fields[2]),
                    Integer.parseInt(fields[3]), Integer.parseInt(fields[4]), queue,
                    myToken, fields[7], Integer.parseInt(fields[8]),
                    Integer.parseInt(fields[9]), Protocol.dec(fields[10]));
        }
        if (fields.length != 12) {
            throw new IllegalArgumentException("Invalid STATE field count: " + fields.length);
        }

        List<String> queue = fields[5].isBlank()
                ? List.of() : Arrays.asList(fields[5].split(","));
        List<String> customers = new ArrayList<>();
        if (!fields[6].isBlank()) {
            for (String detail : fields[6].split(",")) {
                int separator = detail.indexOf('~');
                if (separator < 0) {
                    throw new IllegalArgumentException("Invalid queue detail");
                }
                customers.add(Protocol.dec(detail.substring(separator + 1)));
            }
        }
        myToken = fields[7];
        return new QueueState(fields[1], Integer.parseInt(fields[2]),
                Integer.parseInt(fields[3]), Integer.parseInt(fields[4]), queue,
                customers, fields[7], fields[8], Integer.parseInt(fields[9]),
                Integer.parseInt(fields[10]), Protocol.dec(fields[11]));
    }

    private String decodeError(String value) {
        try {
            return Protocol.dec(value);
        } catch (IllegalArgumentException e) {
            return value;
        }
    }

    public void command(String operation) {
        if (out != null) {
            // CLIENT: write() - Queue Commands
            // Sends commands such as REQUEST_TOKEN, CALL_NEXT, COMPLETE, and SKIP.
            // The server receives these commands and processes the queue operation.
            out.println(operation);---------------------------------------------------------------------------
        }
    }

    public String myToken() {
        return myToken;
    }

    public boolean isConnected() {
        return connected;
    }

    public void close() {
        connected = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
            // The client is shutting down.
        }
    }
}
