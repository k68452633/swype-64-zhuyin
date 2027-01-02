package tw.nine;
import android.content.Context;
import android.view.*;
import android.graphics.drawable.*;
import android.widget.*;

// The window only draws. The initial finger stays captured by InputView.
final class PhoneticStrip {
 final String symbols;
 final int left,cell,downY,height,gap;
 int index=-1;
 PopupWindow window;
 TextView[] labels;
 PhoneticStrip(String s,int x,int y,int width,int unit,int h,int gap){
  symbols=s;downY=y;height=h;this.gap=gap;
  cell=Math.max(1,Math.min(unit,width/s.length()));
  left=Math.max(0,Math.min(width-cell*s.length(),x-cell/2));
 }
 int at(int x,int y){
  if(y<downY-gap-height-cell||y>downY+cell||x<left-cell/3||x>=left+cell*symbols.length()+cell/3)return -1;
  return Math.max(0,Math.min(symbols.length()-1,(x-left)/cell));
 }
 void highlight(int x,int y){
  int next=at(x,y);
  if(index==next)return;
  index=next;
  for(int i=0;i<labels.length;i++){
   TextView v=labels[i];boolean on=i==index;
   v.setTextColor(on?0xffffffff:Theme.popupInk(v.getContext()));
   GradientDrawable bg=new GradientDrawable();
   bg.setCornerRadius(Local.dp(v.getContext(),3));bg.setColor(on?0xff009853:0x00000000);v.setBackground(bg);
  }
 }
 static PhoneticStrip show(View v,int group,int x,int y){
  if(group<0||group>9||v.getWindowToken()==null||v.getWidth()<=0)return null;
  Context c=v.getContext();
  PhoneticStrip p=new PhoneticStrip(ZhuyinEngine.GROUPS[group],x,y,v.getWidth(),Local.dp(c,44),Local.dp(c,58),Local.dp(c,34));
  LinearLayout line=new LinearLayout(c);
  line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  p.labels=new TextView[p.symbols.length()];
  for(int i=0;i<p.labels.length;i++){
   TextView t=KeyPanel.label(c,p.symbols.substring(i,i+1),23);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(p.cell,-1);
   lp.setMargins(2,Local.dp(c,5),2,Local.dp(c,5));lp.width=Math.max(1,p.cell-4);
   line.addView(t,lp);p.labels[i]=t;
  }
  GradientDrawable white=new GradientDrawable();white.setColor(Theme.popupBg(c));white.setCornerRadius(Local.dp(c,5));white.setStroke(1,Theme.popupStroke(c));
  PopupWindow w=new PopupWindow(line,p.cell*p.labels.length,p.height,false);
  w.setBackgroundDrawable(white);w.setElevation(Local.dp(c,6));w.setTouchable(false);
  w.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);w.setAnimationStyle(0);
  p.window=w;p.highlight(x,y);
  try{w.showAsDropDown(v,p.left,y-p.gap-p.height-v.getHeight(),Gravity.LEFT);}
  catch(WindowManager.BadTokenException ex){w.dismiss();return null;}
  return p;
 }
 void close(){if(window!=null){window.dismiss();window=null;}}
}
