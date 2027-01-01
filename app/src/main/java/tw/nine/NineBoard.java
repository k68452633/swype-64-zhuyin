package tw.nine;

import android.content.Context;
import android.view.accessibility.AccessibilityNodeInfo;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;

/** Drawn cells and hit testing use the same edges, also at odd screen widths. */
final class NineBoard extends ViewGroup implements Tap.Board {
 private final View[] cells=new View[20];
 private final Side side;
 private final View enter;
 private int lit=-1;
 private boolean clearing;
 private boolean onRail;
 private static final class Side extends FrameLayout {
  final LinearLayout marks;
  final MarkDrag list;
  Side(Context c){
   super(c);
   setBackground(Theme.sideBg(c));
   setPadding(0,0,0,0);
   ReadingRail reading=new ReadingRail(c,null);
   reading.setVisibility(GONE);
   addView(reading,new FrameLayout.LayoutParams(-1,-1));
   list=new MarkDrag(c,true);marks=list.content;
   addView(list,new FrameLayout.LayoutParams(-1,-1));
   setMotionEventSplittingEnabled(false);
  }
  @Override protected void onMeasure(int ws,int hs){
   int h=MeasureSpec.getSize(hs);
   if(h>0)for(int i=0;i<marks.getChildCount();i++){
    View v=marks.getChildAt(i);
    v.getLayoutParams().height=Math.max(1,Geometry.y(h,i%4+1)-Geometry.y(h,i%4));
   }
   super.onMeasure(ws,hs);
  }
  @Override public boolean dispatchTouchEvent(MotionEvent ev){
   if(ev.getActionMasked()!=MotionEvent.ACTION_DOWN&&list.ownsGesture()){Swipe.rails.remove(this);return super.dispatchTouchEvent(ev);}
   int action=Swipe.rail(this,ev);
   if(action==1){
    MotionEvent cancel=MotionEvent.obtain(ev);
    cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);cancel.recycle();
   }
   if(action!=0)return true;
   return super.dispatchTouchEvent(ev);
  }
 }
 NineBoard(Context c){
  super(c);
  setLayoutDirection(LAYOUT_DIRECTION_LTR);setMotionEventSplittingEnabled(false);
  setBackground(Theme.boardBg(c));setPadding(0,0,0,0);
  side=new Side(c);addView(side);
  for(int i=0;i<cells.length;i++){
   final int pos=i,code=Geometry.CODE[i];if(code<0)continue;
   FrameLayout key=new FrameLayout(c);
   boolean group=code>=48&&code<=57;
   boolean action=!group&&code!=32;
   key.setBackground(Theme.nineKeyBg(c,action));key.setPadding(0,0,0,0);
   switch(code){
    case 8:icon(key,"sym_keyboard_delete_jade","退格");break;
    case 6998:label(key,"切換",18,false);break;
    case 6999:icon(key,"sym_keyboard_speech_mic_jade","語音輸入");break;
    case 0xfed:label(key,"?123",16,false);key.setContentDescription("數字鍵盤");break;
    case 0xb7b:
     label(key,"ABC",16,false);KeyPanel.emojiHint(key);key.setContentDescription("切換英文，長按 Emoji 選擇");
     key.setAccessibilityDelegate(new View.AccessibilityDelegate(){
      @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
       super.onInitializeAccessibilityNodeInfo(host,info);
       if(Local.choosingTone())info.setContentDescription("下一個聲調");
      }
     });
     break;
    case 32:icon(key,"sym_keyboard_space_all_jade","空白");break;
    case 10:icon(key,"sym_keyboard_return_jade","換行");break;
    default:label(key,ZhuyinEngine.GROUPS[code-48],14,true);
   }
   key.setOnClickListener(v->activate(pos));
   key.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
   cells[i]=key;addView(key);
  }
  enter=cells[19];
  updateAction();
 }
 void updateAction(){
  FrameLayout k=(FrameLayout)enter;k.removeAllViews();
  clearing=Local.canClearComposition();
  k.setBackground(clearing?Theme.clearKeyBg(getContext()):Theme.nineKeyBg(getContext(),true));
  k.setPadding(0,0,0,0);
  if(clearing){
   icon(k,"sym_keyboard_return_jade","長按清除未選字");
   ((ImageView)k.getChildAt(0)).setColorFilter(0xffffffff);
   k.setOnLongClickListener(v->{Local.clearComposition();return true;});
  }else{
   k.setOnLongClickListener(null);k.setLongClickable(false);
   String s=KeyPanel.enterLabel();
   if(s.isEmpty())icon(k,"sym_keyboard_return_jade","換行");else label(k,s,16,false);
  }
 }
 void refreshAction(){
  if(clearing!=Local.canClearComposition())updateAction();
 }
 private void label(FrameLayout key,String text,int size,boolean group){
  TextView v=new TextView(getContext());
  v.setText(text);v.setTextColor(Theme.keyInk(getContext()));v.setGravity(Gravity.CENTER);
  v.setMaxLines(1);v.setIncludeFontPadding(false);
  v.setAutoSizeTextTypeUniformWithConfiguration(8,Pulse.scaledKey(size),1,TypedValue.COMPLEX_UNIT_DIP);
  v.setPadding(2,group?Local.dp(getContext(),14):0,2,0);
  v.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  key.setContentDescription(text);key.addView(v,new FrameLayout.LayoutParams(-1,-1));
 }
 private void icon(FrameLayout key,String resource,String desc){
  ImageView iv=new ImageView(getContext());
  iv.setImageDrawable(KeyPanel.art(getContext(),resource));
  Theme.tint(iv);
  iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
  iv.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  key.addView(iv,new FrameLayout.LayoutParams(-1,-1));key.setContentDescription(desc);
 }
 private void place(boolean layout,View v,int left,int top,int right,int bottom){
  if(layout)v.layout(left,top,right,bottom);
  else v.measure(MeasureSpec.makeMeasureSpec(right-left,MeasureSpec.EXACTLY),
                 MeasureSpec.makeMeasureSpec(bottom-top,MeasureSpec.EXACTLY));
 }
 private void arrange(boolean layout,int w,int h){
  place(layout,side,0,0,Geometry.x(w,1),Geometry.y(h,3));
  for(int i=0;i<cells.length;i++)if(cells[i]!=null){
   int c=i%5,r=i/5;
   place(layout,cells[i],Geometry.x(w,c),Geometry.y(h,r),Geometry.x(w,c+1),Geometry.y(h,r+1));
  }
 }
 @Override protected void onMeasure(int ws,int hs){
  int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);
  setMeasuredDimension(w,h);arrange(false,w,h);
 }
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){arrange(true,r-l,b-t);}
 @Override public boolean dispatchTouchEvent(MotionEvent event){
  if(event.getActionMasked()==MotionEvent.ACTION_DOWN)
   onRail=event.getX()<Geometry.x(getWidth(),1)&&event.getY()<Geometry.y(getHeight(),3);
  if(onRail)return super.dispatchTouchEvent(event);
  return Tap.route(this,event);
 }
 private int key(int x,int y){return Geometry.key(getWidth(),getHeight(),x,y);}
 @Override public int nineGroup(int x,int y){
  int i=key(x,y);if(i<0)return -1;
  int code=Geometry.CODE[i];
  if(code==8)return Tap.DELETE;
  if(code==32)return Tap.SPACE;
  if(code==10)return Tap.ENTER;
  if(code==0xb7b)return Tap.ABC;
  return code>=48&&code<=57?code-48:-1;
 }
 @Override public void nineLight(int x,int y){
  int i=key(x,y);if(i==lit)return;
  if(lit>=0)cells[lit].setPressed(false);
  lit=i;if(i>=0)cells[i].setPressed(true);
 }
 View emojiKey(){return cells[16];}
 private void activate(int i){
  int code=Geometry.CODE[i];
  Local.send(this,code,code>=48&&code<=57?ZhuyinEngine.GROUPS[code-48]:null);
 }
 @Override public void nineSend(int x,int y,long time){
  int i=key(x,y);if(i>=0)activate(i);
 }
}
