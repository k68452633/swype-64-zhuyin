package android.view;
// A packet with {pointer ID, x, y} triples, indexed independently of ID.
public class MotionEvent extends InputEvent {
 int a,k;long t;int[] pts;
 public MotionEvent(long time,int action,int index,int... values){a=action;k=index;t=time;pts=values;}
 public int getActionMasked(){return a;} public int getActionIndex(){return k;}
 public int getPointerCount(){return pts.length/3;} public int getPointerId(int i){return pts[i*3];}
 public float getX(int i){return pts[3*i+1];} public float getY(int i){return pts[3*i+2];}
 public long getEventTime(){return t;}
 public int findPointerIndex(int id){for(int i=0;i<getPointerCount();i++)if(getPointerId(i)==id)return i;return -1;}
}
