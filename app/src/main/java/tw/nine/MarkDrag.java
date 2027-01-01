package tw.nine;

import android.content.*;
import android.os.SystemClock;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** A fixed-cell scroll surface: reorder data, not the active touch target. */
final class MarkDrag extends ScrollView implements SharedPreferences.OnSharedPreferenceChangeListener {
 static final int HOLD=280;
 static MarkDrag activeRail;
 final boolean rail,emoji;
 final java.util.function.Consumer<List<String>> onReorder;
 final int cols;
 final LinearLayout content;
 final ArrayList<TextView> cells=new ArrayList<>();
 List<String> order;
 int pointer=-1, candidate=-1, selected=-1;
 boolean dragging,consuming;
 float downX,downY,lastX,lastY;
 ArrayList<String> original;
 private Runnable hold;
 ViewGroup floatHost;
 LiftCard floating;
 float grabX,grabY;
 /** Draw the lifted symbol above the whole window, not clipped to the scrolling rail. */
 static final class LiftCard extends View {
  final String symbol;
  final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
  final int pad,radius;
  final float textSize;
  LiftCard(Context c,String symbol,float textSize){
   super(c);this.symbol=symbol;this.textSize=textSize;pad=Local.dp(c,10);radius=Local.dp(c,7);
   setLayerType(View.LAYER_TYPE_SOFTWARE,null);
   setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  }
  @Override protected void onDraw(Canvas canvas){
   ink.setColor(Theme.railSelectedBg(getContext()));
   ink.setShadowLayer(Local.dp(getContext(),5),0,Local.dp(getContext(),3),0x88000000);
   canvas.drawRoundRect(pad,pad,getWidth()-pad,getHeight()-pad,radius,radius,ink);
   ink.clearShadowLayer();ink.setColor(0xffffffff);ink.setTextSize(textSize);ink.setTextAlign(Paint.Align.CENTER);
   Paint.FontMetrics fm=ink.getFontMetrics();canvas.drawText(symbol,getWidth()/2f,getHeight()/2f-(fm.ascent+fm.descent)/2,ink);
  }
 }
 float centerX(int i){View v=cells.get(i);return (v.getLeft()+v.getRight())/2f+(rail?0:((View)v.getParent()).getLeft());}
 float centerY(int i){View v=cells.get(i);return (v.getTop()+v.getBottom())/2f+(rail?0:((View)v.getParent()).getTop());}
 void lift(){
  View root=getRootView();if(!(root instanceof ViewGroup))return;
  TextView cell=cells.get(selected);floatHost=(ViewGroup)root;
  floating=new LiftCard(getContext(),order.get(selected),cell.getTextSize());
  int w=cell.getWidth()+2*floating.pad,h=cell.getHeight()+2*floating.pad;
  floating.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
  floating.layout(0,0,w,h);floatHost.getOverlay().add(floating);
  grabX=centerX(selected)-lastX;grabY=centerY(selected)-getScrollY()-lastY;
  positionFloat();
  floating.setScaleX(1f);floating.setScaleY(1f);
  floating.animate().scaleX(1.14f).scaleY(1.14f).setDuration(115).start();
 }
 void positionFloat(){
  if(floating==null||floatHost==null)return;
  int[] a=new int[2],b=new int[2];getLocationOnScreen(a);floatHost.getLocationOnScreen(b);
  floating.setTranslationX(a[0]-b[0]+lastX+grabX-floating.getWidth()/2f);
  floating.setTranslationY(a[1]-b[1]+lastY+grabY-floating.getHeight()/2f-Local.dp(getContext(),7));
 }
 void dropFloat(){
  if(floating!=null){floating.animate().cancel();if(floatHost!=null)floatHost.getOverlay().remove(floating);}
  floating=null;floatHost=null;
  for(TextView cell:cells){cell.animate().cancel();cell.setTranslationX(0);cell.setTranslationY(0);}
 }
 void animateShift(int from,int to){
  if(from==to)return;
  int step=to>from?1:-1;
  for(int i=from;i!=to;i+=step){
   TextView v=cells.get(i);v.animate().cancel();
   v.setTranslationX(centerX(i+step)-centerX(i));v.setTranslationY(centerY(i+step)-centerY(i));
   v.animate().translationX(0).translationY(0).setDuration(105).start();
  }
  TextView gap=cells.get(to);gap.animate().cancel();gap.setTranslationX(0);gap.setTranslationY(0);
 }
 final Runnable scrollTick=new Runnable(){public void run(){
  if(!dragging)return;
  int edge=Local.dp(getContext(),28),step=Local.dp(getContext(),13);
  int delta=lastY<edge?-step:lastY>getHeight()-edge?step:0;
  if(delta!=0){scrollBy(0,delta);moveTo(lastX,lastY);}
  postDelayed(this,55);
 }};
 MarkDrag(Context c,boolean rail){this(c,rail,null,null);}
 MarkDrag(Context c,List<String> draft,java.util.function.Consumer<List<String>> changed){this(c,false,draft,changed);}
 private MarkDrag(Context c,boolean rail,List<String> draft,java.util.function.Consumer<List<String>> changed){
  super(c);this.rail=rail;emoji=draft!=null;onReorder=changed;cols=rail?1:emoji?EmojiPrefs.COLS:6;
  setVerticalScrollBarEnabled(!rail);setOverScrollMode(OVER_SCROLL_NEVER);
  content=rail?new RailLines(c):new LinearLayout(c);
  content.setOrientation(LinearLayout.VERTICAL);content.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  addView(content,new ScrollView.LayoutParams(-1,-2));
  order=emoji?new ArrayList<>(draft):Marks.load(c);build();
 }
 void build(){
  content.removeAllViews();cells.clear();
  LinearLayout row=content;
  for(int i=0;i<order.size();i++){
   if(!rail&&i%cols==0){row=new LinearLayout(getContext());row.setOrientation(LinearLayout.HORIZONTAL);content.addView(row,-1,Local.dp(getContext(),emoji?60:48));}
   TextView cell=KeyPanel.label(getContext(),order.get(i),rail?Pulse.markSp:emoji?27:21);
   final int idx=i;
   cell.setOnClickListener(v->{if(rail&&!consuming&&idx<order.size())Local.punctuation(order.get(idx));});
   // An existing click path remains usable for touch and accessibility.
   if(rail)row.addView(cell,new LinearLayout.LayoutParams(-1,Local.dp(getContext(),47)));
   else{
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);int g=Local.dp(getContext(),2);
    p.setMargins(g,g,g,g);row.addView(cell,p);
   }
   cells.add(cell);
  }
  if(!rail&&order.size()%cols!=0)for(int i=order.size()%cols;i<cols;i++)row.addView(new Space(getContext()),new LinearLayout.LayoutParams(0,-1,1));
  paint();
 }
 void paint(){
  for(int i=0;i<cells.size();i++){
   TextView v=cells.get(i);boolean on=dragging&&i==selected;
   v.setText(order.get(i));v.setContentDescription(order.get(i));v.setSelected(on);
   v.setTextColor(on&&floating!=null?0x00000000:on?0xffffffff:!rail&&!emoji&&i<4?Theme.accentInk(getContext()):Theme.keyInk(getContext()));
   KeyPanel.feedback(v,on&&floating!=null?0:on?Theme.railSelectedBg(getContext()):rail?0:!emoji&&i<4?Theme.accentBg(getContext()):Theme.railItemBg(getContext()));
  }
 }
 void replaceDraft(List<String> draft){if(emoji){abort();order=new ArrayList<>(draft);paint();}}
 void reload(){
  if(dragging||emoji)return;
  List<String> next=Marks.load(getContext());
  if(next.equals(order))return;
  boolean resize=next.size()!=order.size();order=next;
  if(resize)build();else paint();
 }
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(!emoji)getContext().getSharedPreferences(Pulse.PREF,0).registerOnSharedPreferenceChangeListener(this);reload();}
 @Override protected void onDetachedFromWindow(){abort();if(!emoji)getContext().getSharedPreferences(Pulse.PREF,0).unregisterOnSharedPreferenceChangeListener(this);super.onDetachedFromWindow();}
 @Override public void onSharedPreferenceChanged(SharedPreferences p,String key){if(Marks.KEY.equals(key)||key==null)reload();}
 static void cancelRail(){if(activeRail!=null)activeRail.abort();}
 boolean ownsGesture(){return consuming;}
 int at(float x,float y,boolean clamp){
  if(cells.isEmpty())return -1;
  if(!clamp&&(x<0||y<0||x>=getWidth()||y>=getHeight()))return -1;
  x=Math.max(0,Math.min(getWidth()-1,x));y=Math.max(0,Math.min(getHeight()-1,y))+getScrollY();
  for(int i=0;i<cells.size();i++){
   View v=cells.get(i);int l=v.getLeft(),t=v.getTop(),r=v.getRight(),b=v.getBottom();
   if(!rail){View row=(View)v.getParent();l+=row.getLeft();r+=row.getLeft();t+=row.getTop();b+=row.getTop();}
   if(x>=l&&x<r&&y>=t&&y<b)return i;
  }
  if(!clamp)return -1;
  // Include inter-cell gaps in the nearest target, and the incomplete final row.
  double best=Double.MAX_VALUE;int nearest=-1;
  for(int i=0;i<cells.size();i++){
   View v=cells.get(i);float cx=(v.getLeft()+v.getRight())/2f,cy=(v.getTop()+v.getBottom())/2f;
   if(!rail){View row=(View)v.getParent();cx+=row.getLeft();cy+=row.getTop();}
   double dist=(x-cx)*(x-cx)+(y-cy)*(y-cy);
   if(dist<best){best=dist;nearest=i;}
  }
  return nearest;
 }
 void stopHold(){if(hold!=null){removeCallbacks(hold);hold=null;}}
 void beginDrag(){
  hold=null;
  if(pointer<0||candidate<0||!isShown()||(rail&&(!Local.enabled||!Local.input.isEmpty())))return;
  long t=SystemClock.uptimeMillis();MotionEvent cancel=MotionEvent.obtain(t,t,MotionEvent.ACTION_CANCEL,lastX,lastY,0);
  super.dispatchTouchEvent(cancel);cancel.recycle();
  original=new ArrayList<>(order);dragging=true;consuming=true;selected=candidate;
  if(rail)activeRail=this;
  if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
  lift();paint();if(Pulse.level>0)Pulse.play(this,Pulse.level);post(scrollTick);
 }
 void moveTo(float x,float y){
  int next=at(x,y,true);
  if(next>=0&&next!=selected){int old=selected;selected=Marks.move(order,selected,next);paint();animateShift(old,next);}
  positionFloat();
 }
 void end(boolean save){
  stopHold();removeCallbacks(scrollTick);
  if(dragging){
   dragging=false;dropFloat();
   if(save){if(emoji){if(onReorder!=null)onReorder.accept(new ArrayList<>(order));}else Marks.save(getContext(),order);}else if(original!=null)order=original;
   original=null;selected=-1;paint();
  }
  if(activeRail==this)activeRail=null;
  pointer=-1;candidate=-1;
  if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
 }
 void abort(){end(false);/* swallow the remainder of a canceled drag */}
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  int action=e.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   end(false);consuming=false;reload();
   pointer=e.getPointerId(0);downX=lastX=e.getX();downY=lastY=e.getY();candidate=at(lastX,lastY,false);
   if(candidate>=0){hold=this::beginDrag;postDelayed(hold,HOLD);}
   return super.dispatchTouchEvent(e);
  }
  if(consuming){
   int n=e.findPointerIndex(pointer);
   if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN||n<0){end(false);return true;}
   lastX=e.getX(n);lastY=e.getY(n);
   if(dragging&&(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP))moveTo(lastX,lastY);
   if(action==MotionEvent.ACTION_UP){end(true);consuming=false;}
   return true;
  }
  int n=e.findPointerIndex(pointer);
  if(action==MotionEvent.ACTION_MOVE&&n>=0){
   lastX=e.getX(n);lastY=e.getY(n);
   int slop=Local.dp(getContext(),Swipe.SLOP);
   if(Math.abs(lastX-downX)>slop||Math.abs(lastY-downY)>slop)stopHold();
  }
  if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_DOWN){stopHold();pointer=-1;}
  return super.dispatchTouchEvent(e);
 }
}
