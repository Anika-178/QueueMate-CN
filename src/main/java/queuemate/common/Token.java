package queuemate.common;

public final class Token {
    public enum Status { WAITING, CALLED, COMPLETED, SKIPPED }
    public final String id, customer;
    public Status status;
    public Token(String id, String customer) { this.id = id; this.customer = customer; this.status = Status.WAITING; }
}
