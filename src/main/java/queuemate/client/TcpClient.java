package queuemate.client;

import queuemate.common.*; import java.io.*; import java.net.*; import java.util.*; import java.util.function.*;

public final class TcpClient implements AutoCloseable {
    private Socket socket; private PrintWriter out; private Thread reader; private Consumer<QueueState> stateListener=s->{}; private Consumer<String> eventListener=s->{}; private String myToken=""; private volatile boolean connected;
    public void connect(String host,int port,String role,String name,Consumer<QueueState> states,Consumer<String> events)throws IOException{stateListener=states;eventListener=events;socket=new Socket();socket.connect(new InetSocketAddress(host,port),3000);out=new PrintWriter(new BufferedWriter(new OutputStreamWriter(socket.getOutputStream())),true);out.println(Protocol.join("HELLO",role,Protocol.enc(name)));connected=true;reader=new Thread(()->readLoop(),"QueueMate-network");reader.setDaemon(true);reader.start();}
    private void readLoop(){try(BufferedReader in=new BufferedReader(new InputStreamReader(socket.getInputStream()))){String s;while((s=in.readLine())!=null)parse(s);}catch(Exception e){eventListener.accept("Disconnected from server.");}finally{connected=false;}}
    private void parse(String s){String[] p=s.split("\\|",-1);try{switch(p[0]){case "STATE" -> stateListener.accept(parseState(p));case "TOKEN" -> {if(p.length!=2)throw new IllegalArgumentException("Invalid TOKEN message");myToken=p[1];eventListener.accept("Your token is "+myToken+".");}case "RESULT" -> {if(p.length!=2)throw new IllegalArgumentException("Invalid RESULT message");eventListener.accept(Protocol.dec(p[1]));}case "ERROR" -> eventListener.accept(p.length>1?decodeError(String.join("|",Arrays.copyOfRange(p,1,p.length))):"The server rejected that operation.");}}catch(Exception e){eventListener.accept("Received an invalid server message.");}}
    private QueueState parseState(String[] p){
        if(p.length==11){List<String> q=p[5].isBlank()?List.of():Arrays.asList(p[5].split(","));myToken=p[6];return new QueueState(p[1],Integer.parseInt(p[2]),Integer.parseInt(p[3]),Integer.parseInt(p[4]),q,myToken,p[7],Integer.parseInt(p[8]),Integer.parseInt(p[9]),Protocol.dec(p[10]));}
        if(p.length!=12)throw new IllegalArgumentException("Invalid STATE field count: "+p.length);
        List<String> q=p[5].isBlank()?List.of():Arrays.asList(p[5].split(","));List<String> customers=new ArrayList<>();if(!p[6].isBlank())for(String detail:p[6].split(",")){int separator=detail.indexOf('~');if(separator<0)throw new IllegalArgumentException("Invalid queue detail");customers.add(Protocol.dec(detail.substring(separator+1)));}myToken=p[7];return new QueueState(p[1],Integer.parseInt(p[2]),Integer.parseInt(p[3]),Integer.parseInt(p[4]),q,customers,p[7],p[8],Integer.parseInt(p[9]),Integer.parseInt(p[10]),Protocol.dec(p[11]));
    }
    private String decodeError(String value){try{return Protocol.dec(value);}catch(IllegalArgumentException e){return value;}}
    public void command(String op){if(out!=null)out.println(op);}
    public String myToken(){return myToken;}
    public boolean isConnected(){return connected;}
    public void close(){connected=false;try{if(socket!=null)socket.close();}catch(IOException ignored){}}
}
