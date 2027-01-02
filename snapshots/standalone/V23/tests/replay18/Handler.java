package android.os;
import java.util.concurrent.*;
public class Handler {
 public static final BlockingQueue<Runnable> tasks=new LinkedBlockingQueue<>();
 public Handler(){}
 public Handler(Looper loop){}
 public boolean post(Runnable task){return tasks.add(task);}
}
