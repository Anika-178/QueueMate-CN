package queuemate.server;
public final class ServerMain { public static void main(String[] a)throws Exception{int p=a.length>0?Integer.parseInt(a[0]):QueueServer.DEFAULT_PORT;try(QueueServer s=new QueueServer(p)){Runtime.getRuntime().addShutdownHook(new Thread(s::close));s.start();}}}
