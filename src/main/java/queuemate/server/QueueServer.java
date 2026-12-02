package queuemate.server;

import queuemate.common.*;
import java.io.*;
import java.net.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class QueueServer implements AutoCloseable {
    public static final int DEFAULT_PORT=5050;
    private final int port; private final QueueManager manager=new QueueManager(); private final Set<Connection> clients=ConcurrentHashMap.newKeySet(); private volatile boolean running; private ServerSocket socket; private ExecutorService pool;
    public QueueServer(int port){this.port=port;}
    public void start() throws IOException { socket=new ServerSocket(port); running=true; pool=Executors.newCachedThreadPool(); System.out.println("QueueMate server listening on TCP port "+socket.getLocalPort()); while(running){try{Socket clientSocket=socket.accept();System.out.println("[TCP] accepted client "+clientSocket.getRemoteSocketAddress());clients.add(new Connection(clientSocket));}catch(IOException e){if(running)System.err.println("Accept failed: "+e.getMessage());}} }
    private void broadcast(){for(Connection c:clients)c.send(manager.state(c.myToken).wire());}
    private final class Connection implements Runnable {
        final Socket socket; PrintWriter out; String role="", name="", myToken="";
        Connection(Socket s){socket=s; pool.submit(this);}
        void send(String s){if(out!=null){out.println(s);if(s.startsWith("STATE|"))System.out.println("[TCP] wrote STATE snapshot to "+role);else if(s.startsWith("TOKEN|"))System.out.println("[TCP] wrote TOKEN response to "+role);}}
        public void run() {
            try (socket) {
                socket.setSoTimeout(0);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socket.getOutputStream())), true);
                String hello = in.readLine();
                System.out.println("[TCP] read HELLO from client");
                if (hello == null) return;
                String[] fields = hello.split("\\|", -1);
                if (fields.length < 2 || !"HELLO".equals(fields[0])) {
                    sendError("Expected HELLO during connection setup.");
                    return;
                }
                role = fields[1];
                name = fields.length > 2 ? Protocol.dec(fields[2]) : "";
                send(manager.state(myToken).wire());
                String command;
                while ((command = in.readLine()) != null) { System.out.println("[TCP] read command " + command.split("\\|", 2)[0] + " from " + role); handle(command); }
            } catch (IllegalArgumentException e) {
                sendError("Malformed connection data.");
            } catch (IOException ignored) {
                // A client disconnect is expected and must not stop the server.
            } finally {
                System.out.println("[TCP] client disconnected: " + role);
                clients.remove(this);
            }
        }
        void handle(String line) {
            if (line == null || line.isBlank()) {
                sendError("Empty command.");
                return;
            }
            String[] fields = line.split("\\|", -1);
            String operation = fields[0];
            if (operation.isBlank()) {
                sendError("Missing command.");
                return;
            }
            String message;
            boolean changed = false;
            switch (operation) {
                case "REQUEST_TOKEN": {
                    Token token = manager.request(name);
                    if (token == null) {
                        sendError("You already have an active token in this session.");
                        return;
                    }
                    myToken = token.id;
                    send("TOKEN|" + token.id);
                    message = "Token " + token.id + " issued to " + name + ".";
                    changed = true;
                    break;
                }
                case "CALL_NEXT":
                    message = manager.callNext();
                    changed = message.startsWith("Called");
                    break;
                case "COMPLETE":
                    message = manager.complete();
                    changed = message.equals("Token completed.");
                    break;
                case "SKIP":
                    message = manager.skip();
                    changed = message.equals("Token skipped.");
                    break;
                case "RESET":
                    message = manager.reset();
                    myToken = "";
                    changed = true;
                    break;
                case "GET_STATE":
                    send(manager.state(myToken).wire());
                    return;
                default:
                    sendError("Unknown operation: " + operation + ".");
                    return;
            }
            sendResult(message);
            if (changed) {
                broadcast();
            } else {
                send(manager.state(myToken).wire());
            }
        }
        private void sendResult(String message) { send("RESULT|" + Protocol.enc(message)); }
        private void sendError(String message) { send("ERROR|" + Protocol.enc(message)); }
    }
    public QueueManager manager(){return manager;}
    public int actualPort(){return socket==null?port:socket.getLocalPort();}
    public void close(){running=false;try{if(socket!=null)socket.close();}catch(IOException ignored){}if(pool!=null)pool.shutdownNow();}
}
