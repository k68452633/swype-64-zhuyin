package tw.nine;
import android.content.Context;
import android.view.*;
import android.widget.LinearLayout;
import android.view.inputmethod.InputConnection;
import java.util.WeakHashMap;

public final class Swipe {
 // Coordinates in dp. Crossing the threshold cancels any pending key or click.
 static final int START=24, STEP=16, SLOP=12;
 float x0,y0,base;
 boolean moving,vertical,drift,blocked;
 int pointer=-1;
 void begin(float x,float y){
  x0=x;y0=y;moving=vertical=drift=false;
  blocked=!Local.input.isEmpty();
 }
 int delta(float x,float y){
  if(vertical)return 0;
  float dx=x-x0,dy=y-y0;
  if(Math.abs(dx)>SLOP||Math.abs(dy)>SLOP)drift=true;
  int first=0;
  if(!moving){
   if(Math.abs(dy)>=START&&Math.abs(dy)>Math.abs(dx)){vertical=true;return 0;}
   if(Math.abs(dx)<START||Math.abs(dx)<1.5f*Math.abs(dy))return 0;
   moving=true;first=dx>0?1:-1;base=x0+first*START;
  }
  int steps=(int)((x-base)/STEP);
  base+=steps*STEP;
  return first+steps;
 }
 void move(float x,float y){
  // Keep recognizing horizontal drags to consume the release without typing,
  // but never commit a candidate or move the cursor during pending Zhuyin.
  if(!Local.input.isEmpty())blocked=true;
  int n=delta(x,y);
  if(n==0||blocked)return;
  DoubleSpace.clear();
  Correction.clear(true);Suggestions.clear(true);QuickAdd.clear(true);
  InputConnection c=Local.ic();
  if(c==null){blocked=true;return;}
  int key=n>0?KeyEvent.KEYCODE_DPAD_RIGHT:KeyEvent.KEYCODE_DPAD_LEFT;
  for(int i=0;i<Math.min(40,Math.abs(n));i++){
   long t=android.os.SystemClock.uptimeMillis();
   for(int a=0;a<=1;a++)c.sendKeyEvent(new KeyEvent(t,t,a,key,0,0,KeyCharacterMap.VIRTUAL_KEYBOARD,0,
     KeyEvent.FLAG_SOFT_KEYBOARD|KeyEvent.FLAG_KEEP_TOUCH_MODE,InputDevice.SOURCE_KEYBOARD));
  }
 }
 // 0 pass, 1 cancel children once, 2 consume subsequent events.
 int dispatch(View view,MotionEvent e){
  float d=view.getResources().getDisplayMetrics().density;
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   pointer=e.getPointerId(0);begin(e.getX()/d,e.getY()/d);return 0;
  }
  if(pointer<0)return 0;
  int index=e.findPointerIndex(pointer);
  boolean was=moving;
  if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN||index<0){
   if(!moving)vertical=true;
  }else if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
   move(e.getX(index)/d,e.getY(index)/d);
  }
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)pointer=-1;
  return moving?(was?2:1):0;
 }
 static final WeakHashMap<View,Swipe> rails=new WeakHashMap<>();
 public static int rail(View v,MotionEvent e){
  if(!Local.enabled)return 0;
  Swipe s=rails.get(v);
  if(s==null){s=new Swipe();rails.put(v,s);}
  return s.dispatch(v,e);
 }
 static final class Pad extends LinearLayout{
  final Swipe swipe=new Swipe();
  Pad(Context c){super(c);}
  @Override protected void onDetachedFromWindow(){KeyPreview.hide();super.onDetachedFromWindow();}
  @Override public boolean dispatchTouchEvent(MotionEvent e){
   int how=swipe.dispatch(this,e);
   if(how==1){
    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);cancel.recycle();
   }
   if(how!=0)return true;
   super.dispatchTouchEvent(e);
   return true;
  }
 }
 static void longKey(View v){
  for(ViewParent p=v.getParent();p!=null;p=p.getParent())
   if(p instanceof Pad){((Pad)p).swipe.vertical=true;break;}
 }
}
