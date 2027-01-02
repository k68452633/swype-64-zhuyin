package tw.nine;

import android.content.Context;
import android.graphics.drawable.*;
import android.os.Build;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.Locale;

// Same key geometry and Jade artwork as the original phone layout.
final class KeyPanel {
 static final String[] LETTERS={"qwertyuiop","asdfghjkl","zxcvbnm"};
 static final String[] ALT={"1234567890","@$&_():;\"","☺!#=/+?"};
 static final int[] BOTTOM={13,12,10,10,20,10,10,15};
 static final String[] LABELS={"swype","?123","中En",","," ",".","mic","enter"};
 static void feedback(View key,int base){
  StateListDrawable states=new StateListDrawable();
  states.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(0xffffffff));
  states.addState(new int[0],new ColorDrawable(base));
  key.setBackground(states);
 }
 static Drawable art(Context c,String name){
  int id=c.getResources().getIdentifier(name,"drawable",c.getPackageName());
  return id==0?new ColorDrawable(0xffeeeeee):c.getDrawable(id);
 }
 static void skin(View v,boolean action){
  StateListDrawable states=new StateListDrawable();
  states.addState(new int[]{android.R.attr.state_pressed},art(v.getContext(),"btn_keyboard_key_pressed_jade"));
  states.addState(new int[0],art(v.getContext(),action?"btn_keyboard_action_key_normal_jade":"btn_keyboard_key_normal_jade"));
  v.setBackground(states);v.setPadding(0,0,0,0);
 }
 static LinearLayout row(LinearLayout body){
  LinearLayout row=new LinearLayout(body.getContext());row.setOrientation(LinearLayout.HORIZONTAL);
  body.addView(row,new LinearLayout.LayoutParams(-1,0,1));return row;
 }
 static void space(LinearLayout row,int w){row.addView(new View(row.getContext()),new LinearLayout.LayoutParams(0,-1,w));}
 static TextView label(Context c,String s,int size){
  TextView t=new TextView(c);t.setText(s);t.setTextColor(0xff424242);
  t.setIncludeFontPadding(false);t.setGravity(Gravity.CENTER);t.setMaxLines(1);
  t.setAutoSizeTextTypeUniformWithConfiguration(9,size,1,TypedValue.COMPLEX_UNIT_SP);
  return t;
 }
 static String enterLabel(){
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  if(e==null||(e.imeOptions&EditorInfo.IME_FLAG_NO_ENTER_ACTION)!=0)return "";
  switch(e.imeOptions&EditorInfo.IME_MASK_ACTION){
   case EditorInfo.IME_ACTION_DONE:return "完成";
   case EditorInfo.IME_ACTION_SEARCH:return "搜尋";
   case EditorInfo.IME_ACTION_SEND:return "傳送";
   case EditorInfo.IME_ACTION_NEXT:return "下一步";
   case EditorInfo.IME_ACTION_GO:return "前往";
   case EditorInfo.IME_ACTION_PREVIOUS:return "上一步";
   default:return "";
  }
 }
 static void voice(){
  Local.dismiss();
  if(Build.VERSION.SDK_INT>=28){
   InputMethodManager imm=(InputMethodManager)Bar.ime.getSystemService(Context.INPUT_METHOD_SERVICE);
   try{
    for(InputMethodInfo ime:imm.getEnabledInputMethodList()){
     if(ime.getPackageName().equals(Bar.ime.getPackageName()))continue;
     for(InputMethodSubtype sub:imm.getEnabledInputMethodSubtypeList(ime,true)){
      if("voice".equalsIgnoreCase(sub.getMode())){Bar.ime.switchInputMethod(ime.getId(),sub);return;}
     }
    }
   }catch(RuntimeException ignored){}
  }
  Bar.toast("請選擇已啟用的語音輸入法");Bar.picker();
 }
 static void key(LinearLayout row,String id,String hint,int weight,boolean upper,Runnable click){
  Context c=row.getContext();FrameLayout k=new FrameLayout(c);
  String icon=null,text=id,desc=id;
  int size=20;
  boolean action=true;
  switch(id){
   case "swype":icon="keyboard_swype_logo_jade";desc="切換輸入法";break;
   case "shift":icon=upper?"sym_keyboard_shifted_jade":"sym_keyboard_shift_jade";desc="切換大小寫";break;
   case "delete":icon="sym_keyboard_delete_jade";desc="退格";break;
   case "mic":icon="sym_keyboard_speech_mic_jade";desc="語音輸入";break;
   case "enter":text=enterLabel();size=16;desc=text.isEmpty()?"換行":text;if(text.isEmpty())icon="sym_keyboard_return_jade";break;
   case "中En":size=15;desc="返回九鍵注音";break;
   case "?123":size=16;desc="數字鍵盤";break;
   case " ":action=false;desc="空白";break;
   case ",":case ".":action=false;break;
   default:action=false;
  }
  skin(k,action);
  if(icon!=null){
   ImageView iv=new ImageView(c);iv.setImageDrawable(art(c,icon));iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
   k.addView(iv,new FrameLayout.LayoutParams(-1,-1));
  }else if(!id.equals(" ")){
   TextView t=label(c,text,size);int pad=Local.dp(c,3);
   t.setPadding(pad,Local.dp(c,action?0:14),pad,0);
   k.addView(t,new FrameLayout.LayoutParams(-1,-1));
  }
  if(!hint.isEmpty()){
   TextView h=new TextView(c);h.setText(hint);h.setTextSize(10);h.setTextColor(0xff929292);h.setIncludeFontPadding(false);
   FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);
   hp.topMargin=Local.dp(c,3);hp.rightMargin=Local.dp(c,4);k.addView(h,hp);
   if(!id.equals(" ")&&!action)k.setOnLongClickListener(v->{Local.commit(hint);return true;});
  }
  k.setContentDescription(desc);
  k.setOnClickListener(v->click.run());
  row.addView(k,new LinearLayout.LayoutParams(0,-1,weight));
 }
 static void english(LinearLayout body,View anchor,boolean upper){
  for(int r=0;r<3;r++){
   LinearLayout row=row(body);
   if(r==1)space(row,5);
   if(r==2)key(row,"shift","",15,upper,()->Local.open(anchor,false,!upper));
   for(int j=0;j<LETTERS[r].length();j++){
    String ch=LETTERS[r].substring(j,j+1);
    final String letter=upper?ch.toUpperCase(Locale.ROOT):ch;
    key(row,letter,ALT[r].substring(j,j+1),10,upper,()->{Local.commit(letter);if(upper)Local.open(anchor,false,false);});
   }
   if(r==1)space(row,5);
   if(r==2)key(row,"delete","",15,upper,Local::delete);
  }
  LinearLayout bottom=row(body);
  String[] hints={"","⧉","","-","EN","'","",""};
  Runnable[] actions={()->{Local.dismiss();Bar.picker();},()->Local.open(anchor,true,false),Local::dismiss,
   ()->Local.commit(","),()->Local.commit(" "),()->Local.commit("."),KeyPanel::voice,Local::enter};
  for(int i=0;i<LABELS.length;i++)key(bottom,LABELS[i],hints[i],BOTTOM[i],upper,actions[i]);
 }
 static LinearLayout build(View anchor,boolean num,boolean upper){
  Context c=anchor.getContext();
  LinearLayout body=new LinearLayout(c);body.setOrientation(LinearLayout.VERTICAL);
  body.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);body.setBackground(art(c,"keyboard_background_jade"));
  body.setPadding(0,0,0,0);
  if(!num){english(body,anchor,upper);return body;}
  for(String letters:new String[]{"123⌫","456+","789/","-0.↵"}){
   LinearLayout row=row(body);
   for(int j=0;j<letters.length();j++){
    String t=letters.substring(j,j+1);
    String id=t.equals("⌫")?"delete":t.equals("↵")?"enter":t;
    key(row,id,"",1,false,()->{
     if(id.equals("delete"))Local.delete();else if(id.equals("enter"))Local.enter();else Local.commit(id);
    });
   }
  }
  LinearLayout bottom=row(body);
  Local.button(bottom,"返回",0,15,Local::dismiss);
  Local.button(bottom,"EN",0,16,()->Local.open(anchor,false,false));
  Local.button(bottom,"空白",0,16,()->Local.commit(" "));
  Local.button(bottom,".",0,19,()->Local.commit("."));
  Local.button(bottom,"@",0,18,()->Local.commit("@"));
  Local.button(bottom,"↵",0,19,Local::enter);
  return body;
 }
}
