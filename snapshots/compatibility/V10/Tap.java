package tw.nine;
import android.view.*;
import android.content.Context;
import java.util.*;
public final class Tap {
 public interface Board { void nineLight(int x,int y); void nineSend(int x,int y,long eventTime); }
 static final String SIMPLE="nine-simple-4";
 static boolean simple=false;
 static final Map<Board,Gate> active=new WeakHashMap<>();
 static void start(Context c){
  Local.start(c);
  simple=Local.enabled||c.getFileStreamPath(SIMPLE).exists();
  clear();
 }
 static class Gate {
  int pointer=-1, revision;
  boolean accept(int action,int id,boolean inside){
   if(action==MotionEvent.ACTION_DOWN){pointer=inside?id:-1;return false;}
   if(action==MotionEvent.ACTION_CANCEL){pointer=-1;return false;}
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
    boolean match=pointer>=0&&id==pointer;
    if(match||action==MotionEvent.ACTION_UP)pointer=-1;
    return match&&inside;
   }
   return false;
  }
 }
 static void clear(){
  for(Board b:new ArrayList<>(active.keySet()))if(b!=null)b.nineLight(-1,-1);
  active.clear();
 }
 public static boolean route(Board board,MotionEvent e){
  if(!simple)return false;
  View v=(View)board;
  Gate g=active.get(board);
  if(g==null){g=new Gate();active.put(board,g);}
  int action=e.getActionMasked();
  int n=action==MotionEvent.ACTION_MOVE?e.findPointerIndex(g.pointer):e.getActionIndex();
  if(action==MotionEvent.ACTION_CANCEL||n<0||n>=e.getPointerCount()){
   g.pointer=-1;g.revision++;board.nineLight(-1,-1);return true;
  }
  int id=e.getPointerId(n);
  if(action!=MotionEvent.ACTION_DOWN&&id!=g.pointer)return true;
  int x=(int)e.getX(n)-v.getPaddingLeft(), y=(int)e.getY(n)-v.getPaddingTop();
  boolean inside=x>=0&&y>=0&&x<v.getWidth()-v.getPaddingLeft()-v.getPaddingRight()&&y<v.getHeight()-v.getPaddingTop()-v.getPaddingBottom();
  boolean send=g.accept(action,id,inside);
  int rev=++g.revision;
  if(inside&&(send||action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE))board.nineLight(x,y);
  else board.nineLight(-1,-1);
  if(send){
   final Gate gate=g;
   v.postDelayed(()->{if(active.get(board)==gate&&gate.revision==rev)board.nineLight(-1,-1);},55);
   board.nineSend(x,y,e.getEventTime());
  }
  return true;
 }
}
