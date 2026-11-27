package queuemate.server;

import queuemate.common.*;
import java.util.*;

public final class QueueManager {
    private final Deque<Token> waiting = new ArrayDeque<>();
    private final Map<String,Token> all = new LinkedHashMap<>();
    private Token current;
    private int next = 1, completed, skipped;

    public synchronized Token request(String customer) {
        for (Token t: all.values()) if (t.customer.equals(customer) && (t.status == Token.Status.WAITING || t.status == Token.Status.CALLED)) return null;
        String id = String.format("T%03d", next++); Token t = new Token(id, customer); waiting.add(t); all.put(id,t); return t;
    }
    public synchronized String callNext() {
        if (current != null) return "Complete or skip the current token first.";
        current = waiting.poll(); if (current == null) return "There are no waiting tokens."; current.status=Token.Status.CALLED; return "Called " + current.id + ".";
    }
    public synchronized String complete() { if (current == null) return "No token is currently being served."; current.status=Token.Status.COMPLETED; completed++; current=null; return "Token completed."; }
    public synchronized String skip() { if (current == null) return "No token is currently being served."; current.status=Token.Status.SKIPPED; skipped++; current=null; return "Token skipped."; }
    public synchronized String reset() { waiting.clear(); all.clear(); current=null; next=1; completed=0; skipped=0; return "Queue reset."; }
    public synchronized QueueState state(String myToken) {
        List<String> q=waiting.stream().map(t->t.id).toList(); List<String> customers=waiting.stream().map(t->t.customer).toList(); String mine=myToken==null?"":myToken, status="NONE", msg=""; int pos=0,ahead=0;
        Token t=all.get(myToken); if(t!=null){status=t.status.name(); if(t.status==Token.Status.CALLED)msg="Your token is being served now."; else if(t.status==Token.Status.COMPLETED)msg="Your service is complete."; else if(t.status==Token.Status.SKIPPED)msg="Your token was skipped.";}
        int i=1; for(Token x:waiting){if(x.id.equals(myToken)){pos=i; ahead=i-1;break;}i++;}
        return new QueueState(current==null?"—":current.id,q.size(),completed,skipped,q,customers,mine,status,pos,ahead,msg);
    }
    public synchronized int size(){return waiting.size();}
}
