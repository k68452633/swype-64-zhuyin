package tw.nine;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

// Non-touchable, anchored to the IME itself so top-row keys can draw above
// the small English/symbol popup. Never intercept the key's own click.
final class KeyPreview {
 private static PopupWindow window;
 private static TextView label;
 private static View owner;
 private static final Runnable expire=KeyPreview::hide;
 static boolean printable(String s){
  return s!=null&&s.codePointCount(0,s.length())==1&&!" ".equals(s)&&!"中".equals(s);
 }
 static boolean allowed(int type){
  int group=type&InputType.TYPE_MASK_CLASS;
  if(group==InputType.TYPE_CLASS_NUMBER)
   return (type&InputType.TYPE_MASK_VARIATION)!=InputType.TYPE_NUMBER_VARIATION_PASSWORD;
  return group!=InputType.TYPE_CLASS_TEXT||Preedit.allowed(type);
 }
 static int xOffset(int center,int width,int total){
  return Math.max(0,Math.min(total-width,center-width/2));
 }
 static void bind(View k){
  k.setOnTouchListener((v,e)->{
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     if(Local.mode==PanelMode.ENGLISH)show(v,null);
     break;
    case MotionEvent.ACTION_MOVE:
     if(owner==v&&(e.getX()<0||e.getX()>=v.getWidth()||e.getY()<0||e.getY()>=v.getHeight()))hide();
     break;
    case MotionEvent.ACTION_UP:
     if(owner==v)v.postDelayed(expire,45);
     break;
    case MotionEvent.ACTION_CANCEL:
     if(owner==v)hide();
     break;
   }
   return false;
  });
 }
 static void hide(){
  if(owner!=null)owner.removeCallbacks(expire);
  owner=null;label=null;
  PopupWindow old=window;window=null;
  if(old!=null)old.dismiss();
 }
 static void alternate(View key,String s){
  if(owner==key&&label!=null)label.setText(s);
 }
 static void commaDown(View v){if(Local.mode==PanelMode.ENGLISH)show(v,",");}
 static void commaEnd(View v,boolean tapped){if(owner==v){if(tapped)v.postDelayed(expire,45);else hide();}}
 private static void show(View v,String literal){
  hide();
  if(!(Bar.view instanceof View)||Bar.ime==null||v.getWindowToken()==null)return;
  EditorInfo info=Bar.ime.getCurrentInputEditorInfo();
  if(info==null||!allowed(info.inputType))return;
  View anchor=(View)Bar.view;
  if(anchor.getWindowToken()==null||anchor.getWidth()<=0||v.getHeight()<=0)return;
  Context c=v.getContext();
  int[] a=new int[2],k=new int[2];
  anchor.getLocationOnScreen(a);v.getLocationOnScreen(k);
  int width=Math.min(anchor.getWidth(),Math.max(Local.dp(c,44),Math.min(Local.dp(c,62),Math.round(v.getWidth()*1.45f))));
  int h=Math.min(Local.dp(c,74),Math.max(Local.dp(c,54),Math.round(v.getHeight()*1.07f)));
  int left=xOffset(k[0]-a[0]+v.getWidth()/2,width,anchor.getWidth());
  int top=k[1]-a[1]-Local.dp(c,3)-h;
  String text=literal!=null?literal:"笑臉".contentEquals(v.getContentDescription())?"☺":v.getContentDescription().toString();
  TextView t=KeyPanel.label(c,text,32);
  t.setTextColor(Theme.popupInk(c));
  t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  GradientDrawable bg=new GradientDrawable();
  bg.setColor(Theme.popupBg(c));bg.setCornerRadius(Local.dp(c,4));
  bg.setStroke(1,Theme.popupStroke(c));
  PopupWindow w=new PopupWindow(t,width,h,false);
  w.setBackgroundDrawable(bg);w.setTouchable(false);w.setOutsideTouchable(false);
  w.setAnimationStyle(0);w.setElevation(Local.dp(c,4));
  w.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
  owner=v;window=w;label=t;
  try{w.showAsDropDown(anchor,left,top-anchor.getHeight(),Gravity.LEFT);}
  catch(WindowManager.BadTokenException e){hide();}
 }
}
