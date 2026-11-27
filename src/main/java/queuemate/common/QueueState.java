package queuemate.common;

import java.util.List;

public final class QueueState {
    public final String serving, myToken, myStatus, message;
    public final int waiting, completed, skipped, position, ahead;
    public final List<String> queue;
    public final List<String> queueCustomers;
    public QueueState(String serving, int waiting, int completed, int skipped, List<String> queue, String myToken, String myStatus, int position, int ahead, String message) {
        this(serving, waiting, completed, skipped, queue, java.util.Collections.nCopies(queue.size(), ""), myToken, myStatus, position, ahead, message);
    }
    public QueueState(String serving, int waiting, int completed, int skipped, List<String> queue, List<String> queueCustomers, String myToken, String myStatus, int position, int ahead, String message) {
        this.serving=serving; this.waiting=waiting; this.completed=completed; this.skipped=skipped; this.queue=List.copyOf(queue); this.queueCustomers=List.copyOf(queueCustomers); this.myToken=myToken; this.myStatus=myStatus; this.position=position; this.ahead=ahead; this.message=message;
    }
    public String wire() {
        StringBuilder details = new StringBuilder();
        for (int i = 0; i < queue.size(); i++) {
            if (i > 0) details.append(',');
            String customer = i < queueCustomers.size() ? queueCustomers.get(i) : "";
            details.append(queue.get(i)).append('~').append(Protocol.enc(customer));
        }
        return Protocol.join("STATE", serving, String.valueOf(waiting), String.valueOf(completed), String.valueOf(skipped), String.join(",", queue), details.toString(), myToken, myStatus, String.valueOf(position), String.valueOf(ahead), Protocol.enc(message));
    }
}
