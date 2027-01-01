package tw.nine;
import android.view.*;
import android.content.Context;
import java.util.*;
public final class Tap {
 public interface Board { int nineGroup(int x,int y); void nineLight(int x,int y); void nineSend(int x,int y,long eventTime); }
 static boolean simple=false;
 static final Map<Board,Gate> active=new WeakHashMap<>();
 static void start(Context c){
  Local.start(c);
  simple=true;
  clear();
 }
 static class Gate {
  int pointer=-1, revision, firstX,firstY,firstGroup=-1;
  Rollover roll;
  final Swipe swipe=new Swipe();
  Runnable pending;
  RepeatDelete deleting;
  PhoneticStrip strip;
  EmojiGesture emoji;
  boolean emojiHeld;
  boolean clearKey;
  void stopTimer(View v){if(pending!=null){v.removeCallbacks(pending);pending=null;}}
  void cancel(View v){
   if(emoji!=null){emoji.cancel();emoji=null;}emojiHeld=false;
   clearKey=false;roll=null;firstGroup=-1;pointer=-1;revision++;stopTimer(v);
   if(deleting!=null){deleting.end(false);deleting=null;}
   if(strip!=null){strip.close();strip=null;}
  }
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
 static final int DELETE=-2, SPACE=-3, ENTER=-4, ABC=-5;
 public static int group(CharSequence label,int[] codes){
  if(codes!=null&&codes.length>0&&codes[0]==8)return DELETE;
  if(codes!=null&&codes.length>0&&codes[0]==32)return SPACE;
  int g=Local.group(0,label);
  if(g>=0)return g;
  if(codes!=null&&codes.length>=2&&codes[0]>=48&&codes[0]<=57&&codes[1]>=0x3105&&codes[1]<=0x3129)return codes[0]-48;
  return -1;
 }
 static void clear(){
  for(Board b:new ArrayList<>(active.keySet()))if(b!=null){
   Gate g=active.get(b);if(g!=null)g.cancel((View)b);b.nineLight(-1,-1);
  }
  RepeatDelete.cancelAll();active.clear();Swipe.rails.clear();
 }
 static final int HOLD=410;
 public static boolean route(Board board,MotionEvent e){
  if(!simple)return false;
  View v=(View)board;
  Gate found=active.get(board);
  if(found==null){found=new Gate();active.put(board,found);}
  final Gate g=found;
  int action=e.getActionMasked();
  if(g.roll!=null&&action!=MotionEvent.ACTION_DOWN){
   g.roll.event(board,v,g,e);return true;
  }
  if(action==MotionEvent.ACTION_POINTER_DOWN){
   if(g.emojiHeld||g.firstGroup==ABC){g.cancel(v);board.nineLight(-1,-1);return true;}
   int next=e.getActionIndex();
   if(Local.enabled&&!Local.alpha&&g.pointer>=0&&g.strip==null&&g.deleting==null
      &&!g.swipe.moving&&!g.swipe.vertical&&Rollover.typing(g.firstGroup)
      &&e.findPointerIndex(g.pointer)>=0&&next>=0&&next<e.getPointerCount()&&Rollover.inside(v,e,next)){
    int x=(int)e.getX(next)-v.getPaddingLeft(),y=(int)e.getY(next)-v.getPaddingTop();
    if(Rollover.typing(board.nineGroup(x,y))){
     g.stopTimer(v);g.revision++;
     g.roll=new Rollover();
     g.roll.down(g.pointer,g.firstX,g.firstY);
     g.roll.event(board,v,g,e);return true;
    }
   }
   g.stopTimer(v);
   if(g.deleting!=null){g.cancel(v);board.nineLight(-1,-1);}
   return true;
  }
  int n=action==MotionEvent.ACTION_MOVE?e.findPointerIndex(g.pointer):e.getActionIndex();
  if(action==MotionEvent.ACTION_CANCEL||n<0||n>=e.getPointerCount()){
   g.cancel(v);board.nineLight(-1,-1);return true;
  }
  int id=e.getPointerId(n);
  if(action!=MotionEvent.ACTION_DOWN&&id!=g.pointer)return true;
  int px=(int)e.getX(n),py=(int)e.getY(n);
  int x=px-v.getPaddingLeft(),y=py-v.getPaddingTop();
  boolean inside=x>=0&&y>=0&&x<v.getWidth()-v.getPaddingLeft()-v.getPaddingRight()&&y<v.getHeight()-v.getPaddingTop()-v.getPaddingBottom();
  boolean up=action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP;
  float d=v.getResources().getDisplayMetrics().density;
  if(action==MotionEvent.ACTION_DOWN){
   g.cancel(v);g.accept(action,id,inside);g.swipe.begin(px/d,py/d);
   if(inside)board.nineLight(x,y);
   int group=inside&&Local.enabled?board.nineGroup(x,y):-1;
   g.firstX=x;g.firstY=y;g.firstGroup=group;
   if(group==ENTER&&Local.canClearComposition()){
    g.clearKey=true;
    final String snapshot=Local.input;
    final android.view.inputmethod.InputConnection owner=Local.ic();
    g.pending=()->{
     g.pending=null;
     if(active.get(board)==g&&g.pointer==id&&g.clearKey&&v.isShown()
        &&owner==Local.ic()&&snapshot.equals(Local.input)&&Local.canClearComposition())Local.clearComposition();
    };
    v.postDelayed(g.pending,HOLD);
   }else if(group==ABC&&board instanceof NineBoard){
    final float rawX=e.getRawX(),rawY=e.getRawY();
    final android.view.inputmethod.InputConnection owner=Local.ic();
    g.pending=()->{
     g.pending=null;
     if(active.get(board)!=g||g.pointer!=id||g.swipe.drift||!v.isShown()||!Local.enabled)return;
     g.emojiHeld=true;
     // Do not flush or replace an unfinished Zhuyin draft.
     if(Local.input.isEmpty()&&owner!=null&&owner==Local.ic())g.emoji=EmojiGesture.held(((NineBoard)board).emojiKey(),id,rawX,rawY);
    };
    v.postDelayed(g.pending,HOLD);
   }else if(group==DELETE){
    g.deleting=RepeatDelete.start(v,Local::delete);
   }else if(group>=0&&!Local.alpha){
    g.pending=()->{
     g.pending=null;
     if(active.get(board)!=g||g.pointer!=id||g.swipe.drift||!v.isShown()||!Local.enabled||Local.ic()==null)return;
     g.strip=PhoneticStrip.show(v,group,px,py);
    };
    v.postDelayed(g.pending,HOLD);
   }
   return true;
  }
  if(up&&g.firstGroup==ABC&&g.pending!=null&&e.getEventTime()-e.getDownTime()>=HOLD){
   Runnable hold=g.pending;g.stopTimer(v);hold.run();
  }
  if(g.emojiHeld){
   if(g.emoji!=null)g.emoji.onTouch(v,e);
   if(up){g.cancel(v);board.nineLight(-1,-1);}
   return true;
  }
  if(g.clearKey){
   // Consume the entire gesture, including release after the draft was cleared.
   // Small finger motion within the red key must not cancel a hold.
   if(!inside||board.nineGroup(x,y)!=ENTER)g.stopTimer(v);
   if(up){
    // If the main thread was busy, the release may arrive before the timer.
    // Respect the actual hold duration and consume release exactly once.
    if(g.pending!=null&&e.getEventTime()-e.getDownTime()>=HOLD){
     Runnable clear=g.pending;g.stopTimer(v);clear.run();
    }
    g.cancel(v);board.nineLight(-1,-1);
   }
   return true;
  }
  if(g.deleting!=null){
   RepeatDelete stream=g.deleting;
   if(!stream.press.repeated)g.swipe.move(px/d,py/d);
   boolean over=inside&&board.nineGroup(x,y)==DELETE;
   if(g.swipe.moving||!over||up){
    boolean once=stream.end(over&&up&&!g.swipe.moving);
    board.nineLight(-1,-1);
    if(up)g.cancel(v);
    else if(g.swipe.moving)g.deleting=null;
    if(once)Local.delete();
   }
   return true;
  }
  if(g.strip!=null){
   PhoneticStrip strip=g.strip;strip.highlight(px,py);
   if(up){
    int i=strip.index;
    g.cancel(v);board.nineLight(-1,-1);
    if(i>=0)Local.direct(strip.symbols.substring(i,i+1));
   }
   return true;
  }
  if(Local.enabled){
   g.swipe.move(px/d,py/d);
   if(g.swipe.drift)g.stopTimer(v);
   if(g.swipe.moving){
    board.nineLight(-1,-1);
    if(up)g.cancel(v);
    return true;
   }
  }
  if(up)g.stopTimer(v);
  boolean send=g.accept(action,id,inside);
  int rev=++g.revision;
  if(inside&&(send||action==MotionEvent.ACTION_MOVE))board.nineLight(x,y);
  else board.nineLight(-1,-1);
  if(send){
   v.postDelayed(()->{if(active.get(board)==g&&g.revision==rev)board.nineLight(-1,-1);},55);
   board.nineSend(x,y,e.getEventTime());
  }
  return true;
 }
}
