package tw.nine;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputConnection;
import android.widget.*;

/** Draw-only popup. The original touch stream remains on its key. */
final class EmojiGesture implements View.OnTouchListener,View.OnAttachStateChangeListener {
 static final int COLS=EmojiPrefs.COLS, ROWS=EmojiPrefs.ROWS;
 static EmojiGesture active;
 final View key;
 final boolean shortTap;
 boolean longFired;
 int pointer=-1,revision;
 float downX,downY;
 boolean dragged;
 InputConnection owner;
 Runnable timer;
 PopupWindow popup;
 LinearLayout grid;
 TextView[] cells;
 String[] values;
 int left,top,cellW,cellH,selected=-1;
 private EmojiGesture(View key,boolean shortTap){this.key=key;this.shortTap=shortTap;}
 static void bind(View key){
  EmojiGesture g=new EmojiGesture(key,false);key.setOnTouchListener(g);key.addOnAttachStateChangeListener(g);
  key.setOnClickListener(v->{});key.setContentDescription("Emoji，長按拖曳選擇");
 }
 // The English comma keeps its original click listener.
 static void bindDual(View key){
  EmojiGesture g=new EmojiGesture(key,true);key.setOnTouchListener(g);key.addOnAttachStateChangeListener(g);
  key.setContentDescription("，長按 Emoji 選擇");
 }
 // NineBoard owns its touch stream; reuse the same popup and selection logic.
 static EmojiGesture held(View key,int id,float x,float y){
  close();EmojiGesture g=new EmojiGesture(key,false);
  g.begin(id,x,y);g.open();return g;
 }
 void begin(int id,float x,float y){
  close();active=this;pointer=id;owner=Local.ic();downX=x;downY=y;longFired=false;key.setPressed(true);
  if(shortTap)KeyPreview.commaDown(key);
 }
 static void close(){if(active!=null)active.cancel();}
 void cancel(){cancel(false);}
 void cancel(boolean tapped){
  if(shortTap)KeyPreview.commaEnd(key,tapped);
  revision++;if(timer!=null){key.removeCallbacks(timer);timer=null;}
  if(popup!=null){popup.dismiss();popup=null;}
  key.setPressed(false);pointer=-1;owner=null;grid=null;selected=-1;dragged=false;
  if(active==this)active=null;
 }
 boolean current(){return active==this&&pointer>=0&&owner!=null&&owner==Local.ic()
  &&Local.enabled&&Local.input.isEmpty()&&key.isShown()&&key.getWindowToken()!=null;}
 static int slot(float x,float y,int left,int top,int w,int h){
  if(w<=0||h<=0||x<left||y<top||x>=left+COLS*w||y>=top+ROWS*h)return -1;
  return (int)((y-top)/h)*COLS+(int)((x-left)/w);
 }
 /** Like PhoneticStrip: project nearby off-panel touches onto the outer cells.
  * All rows remain distinguishable; leaving the extended area cancels. */
 static int extendedSlot(float x,float y,int left,int top,int w,int h,float downY){
  if(w<=0||h<=0||x<left-w||x>=left+(COLS+1)*w
   ||y<top-h||y>Math.max(top+(ROWS+1)*h,downY+h))return -1;
  int col=Math.max(0,Math.min(COLS-1,(int)Math.floor((x-left)/w)));
  int row=Math.max(0,Math.min(ROWS-1,(int)Math.floor((y-top)/h)));
  return row*COLS+col;
 }
 void paintCell(TextView t,boolean on){
  Context c=key.getContext();
  GradientDrawable bg=new GradientDrawable();
  bg.setCornerRadius(Local.dp(c,3));
  bg.setColor(on?0xff009853:Theme.popupBg(c));
  t.setBackground(bg);t.setTextColor(on?Color.WHITE:Theme.popupInk(c));t.setSelected(on);
 }
 void selectAt(float x,float y){
  if(grid==null)return;
  int[] loc=new int[2];grid.getLocationOnScreen(loc);
  // Popup may not have completed its first layout yet.
  if(grid.getWidth()>0&&grid.getHeight()>0){left=loc[0];top=loc[1];}
  // Holding and releasing in place must not insert the projected bottom row.
  if(!dragged){
   int slop=Local.dp(key.getContext(),8);
   dragged=Math.abs(x-downX)>=slop||Math.abs(y-downY)>=slop||slot(x,y,left,top,cellW,cellH)>=0;
   if(!dragged)return;
  }
  int next=extendedSlot(x,y,left,top,cellW,cellH,downY);
  if(next==selected)return;
  if(selected>=0)paintCell(cells[selected],false);
  selected=next;
  if(selected>=0)paintCell(cells[selected],true);
 }
 void open(){
  timer=null;longFired=true;if(!current()){cancel();return;}
  Swipe.longKey(key);KeyPreview.hide();
  Context c=key.getContext();int[] pos=new int[2];key.getLocationOnScreen(pos);
  Rect frame=new Rect();key.getWindowVisibleDisplayFrame(frame);
  int screen=c.getResources().getDisplayMetrics().widthPixels;
  int minX=Math.max(0,frame.left),maxX=frame.right>minX?Math.min(screen,frame.right):screen;
  if(maxX<=minX){minX=0;maxX=screen;}
  cellW=Math.max(1,Math.min(Local.dp(c,52),(maxX-minX)/COLS));
  cellH=Local.dp(c,49);
  int w=COLS*cellW,h=ROWS*cellH;
  left=Math.max(minX,Math.min(maxX-w,pos[0]+key.getWidth()/2-w/2));
  top=pos[1]-h-Local.dp(c,5);
  values=EmojiPrefs.values(c);cells=new TextView[EmojiPrefs.COUNT];
  grid=new LinearLayout(c);grid.setOrientation(LinearLayout.VERTICAL);grid.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  int gap=Math.max(0,Math.min(Local.dp(c,4),Math.min(cellW-1,cellH-1)));
  int before=gap/2,after=gap-before;
  for(int r=0;r<ROWS;r++){
   LinearLayout row=new LinearLayout(c);grid.addView(row,new LinearLayout.LayoutParams(w,cellH));
   for(int col=0;col<COLS;col++){
    int i=r*COLS+col;TextView t=KeyPanel.label(c,values[i],28);
    t.setContentDescription(values[i]);paintCell(t,false);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(cellW-gap,cellH-gap);
    lp.setMargins(before,before,after,after);
    row.addView(t,lp);cells[i]=t;
   }
  }
  PopupWindow p=new PopupWindow(grid,w,h,false);
  p.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));p.setElevation(0);p.setTouchable(false);
  p.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);p.setAnimationStyle(0);popup=p;
  try{p.showAsDropDown(key,left-pos[0],top-pos[1]-key.getHeight(),Gravity.LEFT);}
  catch(RuntimeException unavailable){cancel();}
 }
 @Override public boolean onTouch(View v,MotionEvent e){
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   begin(e.getPointerId(0),e.getRawX(),e.getRawY());
   int token=++revision;timer=()->{if(token==revision)open();};
   key.postDelayed(timer,Tap.HOLD);return true;
  }
  if(active!=this)return true;
  if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN||e.findPointerIndex(pointer)<0||!current()){cancel();return true;}
  float x=e.getRawX(),y=e.getRawY();
  if(popup==null&&action==MotionEvent.ACTION_MOVE){
   int slop=Local.dp(key.getContext(),Swipe.SLOP);
   if(Math.abs(x-downX)>slop||Math.abs(y-downY)>slop){cancel();return true;}
  }
  if(popup!=null&&(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP))selectAt(x,y);
  if(action==MotionEvent.ACTION_UP){
   String chosen=popup!=null&&selected>=0?values[selected]:null;
   boolean allowed=current();
   boolean tap=shortTap&&!longFired&&popup==null&&e.getEventTime()-e.getDownTime()<Tap.HOLD
     &&e.getX()>=0&&e.getX()<key.getWidth()&&e.getY()>=0&&e.getY()<key.getHeight();
   cancel(allowed&&tap);
   if(allowed&&chosen!=null){if(Voice.ready())Voice.clear();Local.commit(chosen);Bar.refresh();}
   else if(allowed&&tap)key.performClick();
  }
  return true;
 }
 @Override public void onViewAttachedToWindow(View v){}
 @Override public void onViewDetachedFromWindow(View v){if(active==this)cancel();}
}
