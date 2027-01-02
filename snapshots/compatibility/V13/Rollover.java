package tw.nine;

import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;

// This path owns only overlapping taps on Zhuyin groups and the space key.
// Pointer IDs stay stable even when Android reorders the event's pointer array.
final class Rollover {
 static boolean typing(int group){return group>=0&&group<=9||group==Tap.SPACE;}
 static final class Contact {
  final int id,x,y;
  Contact(int id,int x,int y){this.id=id;this.x=x;this.y=y;}
 }
 private final ArrayList<Contact> pending=new ArrayList<>(3);
 private int find(int id){
  for(int i=0;i<pending.size();i++)if(pending.get(i).id==id)return i;
  return -1;
 }
 void down(int id,int x,int y){
  if(find(id)<0)pending.add(new Contact(id,x,y));
 }
 static boolean inside(View v,MotionEvent e,int i){
  return i>=0&&e.getX(i)>=v.getPaddingLeft()&&e.getY(i)>=v.getPaddingTop()
    &&e.getX(i)<v.getWidth()-v.getPaddingRight()&&e.getY(i)<v.getHeight()-v.getPaddingBottom();
 }
 void event(Tap.Board board,View v,Tap.Gate gate,MotionEvent e){
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_CANCEL){
   gate.cancel(v);board.nineLight(-1,-1);return;
  }
  if(action==MotionEvent.ACTION_MOVE)return;
  int n=e.getActionIndex();
  if(n<0||n>=e.getPointerCount()){gate.cancel(v);board.nineLight(-1,-1);return;}
  int id=e.getPointerId(n);
  if(action==MotionEvent.ACTION_POINTER_DOWN){
   int x=(int)e.getX(n)-v.getPaddingLeft(),y=(int)e.getY(n)-v.getPaddingTop();
   if(inside(v,e,n)&&typing(board.nineGroup(x,y))){
    down(id,x,y);board.nineLight(x,y);
   }
   return;
  }
  if(action!=MotionEvent.ACTION_UP&&action!=MotionEvent.ACTION_POINTER_UP)return;
  // If B lifts before A, commit A and then B on that same release.
  // A's later release no longer has a queued contact and cannot duplicate A.
  int last=find(id);
  for(int k=0;k<=last;k++){
   Contact key=pending.remove(0);
   if(inside(v,e,e.findPointerIndex(key.id)))board.nineSend(key.x,key.y,e.getEventTime());
   if(gate.roll!=this)return; // A commit ended or replaced the current input session.
  }
  if(action==MotionEvent.ACTION_UP){
   gate.cancel(v);board.nineLight(-1,-1);
  }else if(pending.isEmpty())board.nineLight(-1,-1);
  else{
   Contact top=pending.get(pending.size()-1);
   board.nineLight(top.x,top.y);
  }
 }
}
