package tw.nine;
import android.view.*;
import android.view.inputmethod.InputConnection;

// One repeat stream for all layouts. Short presses wait for release so a
// horizontal cursor gesture can cancel a key without deleting anything.
final class RepeatDelete implements Runnable {
 static final int DELAY=400, INTERVAL=90;
 static RepeatDelete active;
 final View view;
 final InputConnection owner;
 final Runnable action;
 final Press press=new Press();
 static final class Press {
  boolean repeated,ended;
  boolean tick(boolean valid){
   if(ended||!valid){ended=true;return false;}
   repeated=true;return true;
  }
  boolean release(boolean inside){
   boolean single=inside&&!ended&&!repeated;
   ended=true;
   return single;
  }
 }
 private RepeatDelete(View v,Runnable task){
  view=v;action=task;owner=Local.ic();
 }
 static RepeatDelete start(View v,Runnable task){
  cancelAll();
  RepeatDelete stream=new RepeatDelete(v,task);
  active=stream;
  v.postDelayed(stream,DELAY);
  return stream;
 }
 static void cancelAll(){if(active!=null)active.end(false);}
 boolean valid(){
  return active==this&&Local.enabled&&owner!=null&&view.isShown()
      &&view.isAttachedToWindow()&&owner==Local.ic();
 }
 boolean end(boolean inside){
  boolean single=press.release(inside&&valid());
  if(active==this)active=null;
  view.removeCallbacks(this);
  return single;
 }
 public void run(){
  if(!press.tick(valid())){end(false);return;}
  Swipe.longKey(view);
  action.run();
  if(active==this&&!press.ended)view.postDelayed(this,INTERVAL);
 }
 static void bind(View key,Runnable click){
  key.setOnTouchListener(new View.OnTouchListener(){
   RepeatDelete stream;
   int pointer=-1;
   public boolean onTouch(View v,MotionEvent e){
    int a=e.getActionMasked();
    if(a==MotionEvent.ACTION_DOWN){
     pointer=e.getPointerId(0);v.setPressed(true);stream=start(v,click);return true;
    }
    if(stream==null)return true;
    int i=e.findPointerIndex(pointer);
    boolean inside=i>=0&&e.getX(i)>=0&&e.getX(i)<v.getWidth()&&e.getY(i)>=0&&e.getY(i)<v.getHeight();
    if(!inside||a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_POINTER_DOWN
       ||a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP){
     boolean tap=stream.end(inside&&a==MotionEvent.ACTION_UP);
     stream=null;pointer=-1;v.setPressed(false);
     if(tap)v.performClick();
    }
    return true;
   }
  });
 }
}
