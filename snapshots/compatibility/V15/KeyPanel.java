package tw.nine;

import android.content.Context;
import android.graphics.drawable.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.ArrayList;
import android.os.SystemClock;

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
 static void voice(){Voice.start("en-US");}
 static final String[][] NUMBERS={
  {",","1","2","3","delete"},
  {".","4","5","6","mic"},
  {"?","7","8","9","swype"},
  {"中","!","*","0","#","enter"}
 };
 static final int[] NUM_WIDTHS={23,21,21,21,14}, LAST_WIDTHS={12,11,21,21,21,14};
 static void numberKey(String id){
  switch(id){
   case "delete":Local.delete();return;
   case "enter":Local.enter();return;
   case "中":Local.dismiss();return;
   case "mic":Local.voice();return;
   case "swype":Local.dismiss();Bar.picker();return;
   default:Local.commit(id);
  }
 }
 static void digits(LinearLayout body){
  for(int i=0;i<NUMBERS.length;i++){
   LinearLayout line=row(body);
   int[] widths=i==3?LAST_WIDTHS:NUM_WIDTHS;
   for(int j=0;j<NUMBERS[i].length;j++){
    String id=NUMBERS[i][j];
    key(line,id,"",widths[j],false,()->numberKey(id),true);
   }
  }
 }
 static FrameLayout key(LinearLayout row,String id,String hint,int weight,boolean upper,Runnable click){
  return key(row,id,hint,weight,upper,click,false);
 }
 static FrameLayout key(LinearLayout row,String id,String hint,int weight,boolean upper,Runnable click,boolean numeric){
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
   case "中":size=17;desc="返回九鍵注音";break;
   case "中En":size=15;desc="返回九鍵注音";break;
   case "?123":size=16;desc="開啟符號表";break;
   case "page1":icon="sym_keyboard_sym_etching_1_jade";desc="切換到符號第二頁";break;
   case "page2":icon="sym_keyboard_sym_etching_2_jade";desc="切換到符號第一頁";break;
   case "☺":icon="keyboard_emoticon_primary_jade";desc="笑臉";action=false;break;
   case "ABC":size=16;desc="返回英文鍵盤";break;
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
   t.setPadding(pad,Local.dp(c,action||numeric?0:14),pad,0);
   k.addView(t,new FrameLayout.LayoutParams(-1,-1));
  }
  if(!hint.isEmpty()){
   TextView h=new TextView(c);h.setText(hint);h.setTextSize(10);h.setTextColor(0xff929292);h.setIncludeFontPadding(false);
   FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);
   hp.topMargin=Local.dp(c,3);hp.rightMargin=Local.dp(c,4);k.addView(h,hp);
   if(!id.equals(" ")&&!action)k.setOnLongClickListener(v->{Swipe.longKey(v);KeyPreview.alternate(v,hint);Local.commit(hint);return true;});
  }
  k.setContentDescription(desc);
  if(KeyPreview.printable(id))KeyPreview.bind(k);
  k.setOnClickListener(v->click.run());
  if("delete".equals(id))RepeatDelete.bind(k,click);
  row.addView(k,new LinearLayout.LayoutParams(0,-1,weight));
  return k;
 }
 // Keep the window and keys attached during a double tap.
 static final class English {
  final ShiftState shift;
  final ArrayList<FrameLayout> letters=new ArrayList<>();
  FrameLayout arrow;
  English(LinearLayout body,View anchor,boolean upper){
   shift=new ShiftState(upper);
   for(int r=0;r<3;r++){
    LinearLayout row=row(body);
    if(r==1)space(row,5);
    if(r==2)arrow=key(row,"shift","",15,upper,()->{shift.tap(SystemClock.uptimeMillis());refresh();});
    for(int j=0;j<LETTERS[r].length();j++){
     String ch=LETTERS[r].substring(j,j+1),hint=ALT[r].substring(j,j+1);
     FrameLayout k=key(row,ch,hint,10,upper,()->{
      boolean once=shift.upper()&&!shift.locked();
      Local.commit(shift.letter(ch));shift.typed();
      if(once)refresh();
     });
     k.setOnLongClickListener(v->{Swipe.longKey(v);KeyPreview.alternate(v,hint);shift.interrupt();Local.commit(hint);return true;});
     letters.add(k);
    }
    if(r==1)space(row,5);
    if(r==2)key(row,"delete","",15,upper,()->{shift.interrupt();Local.delete();});
   }
   LinearLayout bottom=row(body);
   String[] hints={"","","","-","","'","",""};
   Runnable[] actions={()->{Local.dismiss();Bar.picker();},()->Symbols.show(body,anchor,0),Local::dismiss,
    ()->Local.commit(","),()->Local.commit(" "),()->Local.commit("."),KeyPanel::voice,Local::enter};
   for(int i=0;i<LABELS.length;i++){
    Runnable action=actions[i];
    FrameLayout k=key(bottom,LABELS[i],hints[i],BOTTOM[i],upper,()->{shift.interrupt();action.run();});
    if(i==3||i==5){
     String hint=hints[i];
     k.setOnLongClickListener(v->{Swipe.longKey(v);KeyPreview.alternate(v,hint);shift.interrupt();Local.commit(hint);return true;});
    }
   }
   refresh();
  }
  void refresh(){
   int i=0;
   for(String line:LETTERS)for(int j=0;j<line.length();j++){
    FrameLayout k=letters.get(i++);
    String s=shift.letter(line.substring(j,j+1));
    ((TextView)k.getChildAt(0)).setText(s);
    k.setContentDescription(s);
   }
   ImageView icon=(ImageView)arrow.getChildAt(0);
   icon.setImageDrawable(art(arrow.getContext(),shift.locked()?"sym_keyboard_shiftlocked_jade":
    shift.upper()?"sym_keyboard_shifted_jade":"sym_keyboard_shift_jade"));
   if(shift.locked())icon.setColorFilter(0xff00735b);else icon.clearColorFilter();
   arrow.setContentDescription(shift.locked()?"大寫已鎖定，點一下解除":shift.upper()?"下一個字母大寫":"大寫，連按兩下鎖定");
  }
 }
 static LinearLayout build(View anchor,boolean num,boolean upper){
  Context c=anchor.getContext();
  LinearLayout body=new Swipe.Pad(c);body.setOrientation(LinearLayout.VERTICAL);
  body.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);body.setBackground(art(c,"keyboard_background_jade"));
  body.setPadding(0,0,0,0);
  fill(body,anchor,num,upper);
  return body;
 }
 static void fill(LinearLayout body,View anchor,boolean num,boolean upper){
  KeyPreview.hide();body.removeAllViews();
  if(num)digits(body);
  else new English(body,anchor,upper);
 }
}
