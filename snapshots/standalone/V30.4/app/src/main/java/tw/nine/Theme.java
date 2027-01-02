package tw.nine;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.graphics.drawable.*;
import android.widget.ImageView;

/** Light (original Jade) and Dark color palettes. Light mode keeps V24/V25 unchanged. */
final class Theme {
 static final int LIGHT=0, DARK=1, SYSTEM=2;

 static boolean dark(Context c){
  if(Pulse.theme==DARK)return true;
  if(Pulse.theme==SYSTEM&&c!=null){
   int night=c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK;
   return night==Configuration.UI_MODE_NIGHT_YES;
  }
  return false;
 }

 static int barBg(Context c){return dark(c)?0xff181b20:0xffeaeaea;}
 static int barPressed(Context c){return dark(c)?0xff2e373e:0xffffffff;}
 static int barInk(Context c){return dark(c)?0xffd8e0e8:0xff102d37;}
 static int barDivider(Context c){return dark(c)?0xff2c323b:0xffcecece;}
 static int primaryGreen(Context c){return dark(c)?0xff4dd0a4:0xff008e4b;}
 static int candidateInk(Context c){return dark(c)?0xffc4ccd4:0xff696969;}
 static int activeTagBg(Context c){return dark(c)?0xff1c332e:0xffdeeee9;}
 static int activeTagInk(Context c){return dark(c)?0xff6bd6c0:0xff006855;}
 static int accentBg(Context c){return dark(c)?0xff1e3832:0xffc6e4dc;}
 static int accentInk(Context c){return dark(c)?0xff76dfc8:0xff005546;}
 static int undoBg(Context c){return dark(c)?0xff1e3530:0xffd5eae3;}
 static int numActiveBg(Context c){return dark(c)?0xff1e2e2b:0xffd6e8e3;}
 static int numActiveInk(Context c){return dark(c)?0xff6bc4b0:0xff35695c;}
 static int voiceInk(Context c){return dark(c)?0xff7ae0ca:0xff0a4e42;}
 static int warnBg(Context c){return dark(c)?0xff3b2c16:0xfffff0d4;}
 static int warnInk(Context c){return dark(c)?0xffffb74d:0xff8a5300;}
 static int fullBg(Context c){return dark(c)?0xff3e1d1d:0xfffde0dc;}
 static int fullInk(Context c){return dark(c)?0xffff8a80:0xffb3261e;}

 static int keyInk(Context c){return dark(c)?0xffe6eaef:0xff424242;}
 static int hintInk(Context c){return dark(c)?0xff8e99a4:0xff929292;}
 static int iconTint(Context c){return dark(c)?0xffd8e0e8:0;}

 static int railBg(Context c){return dark(c)?0xff1c2026:0xffeeeeee;}
 static int railItemBg(Context c){return dark(c)?0xff262a30:0xfff2f2f2;}
 static int railItemInk(Context c){return dark(c)?0xffe6eaef:0xff303834;}
 static int railSelectedBg(Context c){return dark(c)?0xff16796a:0xff13695d;}
 static int railPressedBg(Context c){return dark(c)?0xff2b4e47:0xffb5d8ce;}
 static int railDivider(Context c){return dark(c)?0xff3a464c:0xffa6bcb6;}

 static int sheetPaper(Context c){return dark(c)?0xff1d2127:0xffffffff;}
 static int sheetLine(Context c){return dark(c)?0xff2f353e:0xffcecece;}
 static int sheetInk(Context c){return dark(c)?0xffe6eaef:0xff444444;}
 static int sheetCloseInk(Context c){return dark(c)?0xffa8b2bc:0xff6a6a6a;}
 static int sheetPressed(Context c){return dark(c)?0xff22453c:0xffd3e9de;}

 static int popupBg(Context c){return dark(c)?0xff2c313a:0xffffffff;}
 static int popupStroke(Context c){return dark(c)?0xff464e5a:0xffd8d8d8;}
 static int popupInk(Context c){return dark(c)?0xfff0f4f8:0xff262626;}

 static Drawable boardBg(Context c){
  return dark(c)?new ColorDrawable(0xff121417):KeyPanel.art(c,"keyboard_background_jade");
 }

 static Drawable keyBg(Context c,boolean action,boolean fiveRow){
  StateListDrawable states=new StateListDrawable();
  if(dark(c)){
   states.addState(new int[]{android.R.attr.state_pressed},darkCap(c,0xff3a464c,0xff4d5d66));
   states.addState(new int[0],darkCap(c,action?0xff1c2026:0xff262a30,action?0xff2d333b:0xff363c45));
   return states;
  }
  states.addState(new int[]{android.R.attr.state_pressed},KeyPanel.art(c,"btn_keyboard_key_pressed_jade"));
  String normal=fiveRow
   ?(action?"btn_keyboard_action_key_normal5row_jade":"btn_keyboard_key_normal5row_jade")
   :(action?"btn_keyboard_action_key_normal_jade":"btn_keyboard_key_normal_jade");
  states.addState(new int[0],KeyPanel.art(c,normal));
  return states;
 }

 static Drawable sideBg(Context c){
  return dark(c)?darkCap(c,0xff1c2026,0xff2d333b):KeyPanel.art(c,"btn_keyboard_key_normal5row_jade");
 }

 private static Drawable darkCap(Context c,int fill,int border){
  GradientDrawable g=new GradientDrawable();
  g.setColor(fill);
  g.setCornerRadius(Local.dp(c,4));
  g.setStroke(Math.max(1,Local.dp(c,1)/2),border);
  int pad=Math.max(1,Local.dp(c,2));
  return new InsetDrawable(g,pad,pad,pad,pad);
 }

 static void tint(ImageView iv){
  int color=iconTint(iv.getContext());
  if(color!=0)iv.setColorFilter(color,PorterDuff.Mode.SRC_IN);
  else iv.clearColorFilter();
 }
}
