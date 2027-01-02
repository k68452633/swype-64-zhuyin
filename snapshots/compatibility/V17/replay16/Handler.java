package android.os;
import java.util.concurrent.*;
public class Handler {
 public final BlockingQueue<Runnable> tasks=new LinkedBlockingQueue<>();
 public boolean post(Runnable task){return tasks.add(task);}
}
