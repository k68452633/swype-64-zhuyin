package tw.nine;

import android.content.Context;
import android.graphics.drawable.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.Arrays;
import android.os.SystemClock;

// Same key geometry and Jade artwork as the original phone layout.
final class KeyPanel {
 static final String[] LETTERS={"qwertyuiop","asdfghjkl","zxcvbnm"};
 static final String[] ALT={"1234567890","@$&_():;\"","-!#=/+?"};
 static final int[] BOTTOM={19,16,10,30,10,15};
 static final String[] LABELS={"?123","中",","," ",".","enter"};
 static void feedback(View key,int base){
  StateListDrawable states=new StateListDrawable();
  states.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(Theme.barPressed(key.getContext())));
  states.addState(new int[0],new ColorDrawable(base));
  key.setBackground(states);
 }
 static Drawable art(Context c,String name){
  int id=c.getResources().getIdentifier(name,"drawable",c.getPackageName());
  return id==0?new ColorDrawable(0xffeeeeee):c.getDrawable(id);
 }
 static void skin(View v,boolean action){
  v.setBackground(Theme.keyBg(v.getContext(),action,false));v.setPadding(0,0,0,0);
 }
 static void emojiHint(FrameLayout key){
  Context c=key.getContext();ImageView hint=new ImageView(c);
  hint.setImageDrawable(art(c,"keyboard_emoticon_primary_jade"));Theme.tint(hint);
  hint.setScaleType(ImageView.ScaleType.FIT_CENTER);hint.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(Local.dp(c,13),Local.dp(c,13),Gravity.TOP|Gravity.RIGHT);
  p.topMargin=Local.dp(c,4);p.rightMargin=Local.dp(c,5);key.addView(hint,p);
 }
 static LinearLayout row(LinearLayout body){
  LinearLayout row=new LinearLayout(body.getContext());row.setOrientation(LinearLayout.HORIZONTAL);
  body.addView(row,new LinearLayout.LayoutParams(-1,0,1));return row;
 }
 static void space(LinearLayout row,int w){row.addView(new View(row.getContext()),new LinearLayout.LayoutParams(0,-1,w));}
 static TextView label(Context c,String s,int size){
  TextView t=new TextView(c);t.setText(s);t.setTextColor(Theme.keyInk(c));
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
 static final String[][] NUMBERS={
  {",","1","2","3","delete"},
  {"-","4","5","6","切換"},
  {"☺","7","8","9","mic"},
  {"中","%","0",".","enter"}
 };
 static final int[] NUM_WIDTHS={23,21,21,21,14}, LAST_WIDTHS={23,21,21,21,14};
 static void numberKey(String id){
  switch(id){
   case "delete":Local.delete();return;
   case "enter":Local.enter();return;
   case "中":Local.dismiss();return;
   case "mic":Local.voice();return;
   case "切換":Bar.picker();return;
   default:Suggestions.letter(id);
  }
 }
 static void digits(LinearLayout body){
  String[] phrases=NumberPhrases.values(body.getContext()),aliases=NumberPhrases.aliases(body.getContext());
  body.setTag(NumberPhrases.snapshot(body.getContext()));
  for(int i=0;i<NUMBERS.length;i++){
   LinearLayout line=row(body);
   int[] widths=i==3?LAST_WIDTHS:NUM_WIDTHS;
   for(int j=0;j<NUMBERS[i].length;j++){
    String id=NUMBERS[i][j];
    String phrase=NumberPhrases.value(phrases,id);
    FrameLayout k=key(line,id,phrase,widths[j],false,()->numberKey(id),true);
    String alias=NumberPhrases.value(aliases,id);
    if(!phrase.isEmpty()&&!alias.isEmpty())((TextView)k.getChildAt(1)).setText(alias);
   }
  }
 }
 static void refreshDigits(LinearLayout body,View anchor){
  if(body!=null&&body.getTag() instanceof String[]&&
   !Arrays.equals((String[])body.getTag(),NumberPhrases.snapshot(body.getContext())))
   fill(body,anchor,true,false);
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
   case "切換":size=18;desc="切換";break;
   case "shift":icon=upper?"sym_keyboard_shifted_jade":"sym_keyboard_shift_jade";desc="切換大小寫";break;
   case "delete":icon="sym_keyboard_delete_jade";desc="退格";break;
   case "mic":icon="sym_keyboard_speech_mic_jade";desc="語音輸入";break;
   case "enter":text=enterLabel();size=16;desc=text.isEmpty()?"換行":text;if(text.isEmpty())icon="sym_keyboard_return_jade";break;
   case "中":size=17;desc="返回九鍵注音";break;
   case "?123":size=16;desc="開啟符號表";break;
   case "page1":icon="sym_keyboard_sym_etching_1_jade";desc="切換到符號第二頁";break;
   case "page2":icon="sym_keyboard_sym_etching_2_jade";desc="切換到符號第一頁";break;
   case "☺":icon="keyboard_emoticon_primary_jade";desc="笑臉";action=false;break;
   case "ABC":size=16;desc="返回英文鍵盤";break;
   case " ":action=false;desc="空白";break;
   case ",":case ".":action=false;break;
   default:action=false;
  }
  if(numeric){k.setBackground(Theme.nineKeyBg(c,action));k.setPadding(0,0,0,0);}else skin(k,action);
  if(icon!=null){
   ImageView iv=new ImageView(c);iv.setImageDrawable(art(c,icon));Theme.tint(iv);iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
   k.addView(iv,new FrameLayout.LayoutParams(-1,-1));
  }else if(!id.equals(" ")){
   TextView t=label(c,text,Pulse.scaledKey(size));int pad=Local.dp(c,3);
   t.setPadding(pad,Local.dp(c,action||(numeric&&hint.isEmpty())?0:14),pad,0);
   if(numeric&&(id.equals("切換")||id.equals("enter"))){t.setAutoSizeTextTypeUniformWithConfiguration(8,Pulse.scaledKey(size),1,TypedValue.COMPLEX_UNIT_DIP);t.setPadding(2,0,2,0);}
   k.addView(t,new FrameLayout.LayoutParams(-1,-1));
  }
  if(!hint.isEmpty()){
   TextView h=new TextView(c);h.setText(hint);h.setTextSize(10);h.setTextColor(Theme.hintInk(c));h.setIncludeFontPadding(false);
   if(numeric){
    // Fit a one-line label in the upper center; never expand a key or overlap its digit.
    h.setGravity(Gravity.CENTER);h.setSingleLine(true);h.setHorizontallyScrolling(false);
    h.setAutoSizeTextTypeUniformWithConfiguration(8,10,1,TypedValue.COMPLEX_UNIT_SP);
    h.setEllipsize(android.text.TextUtils.TruncateAt.END);
    h.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-1,Local.dp(c,16),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
    hp.topMargin=Local.dp(c,3);hp.leftMargin=hp.rightMargin=Local.dp(c,4);k.addView(h,hp);
    final InputConnection owner=Local.ic();
    k.setOnLongClickListener(v->{
     Swipe.longKey(v);
     if(Local.enabled&&Local.mode==PanelMode.DIGITS&&owner!=null&&Local.ic()==owner
      &&v.getParent() instanceof View&&((View)v.getParent()).getParent()==Local.panel){
      if(Voice.ready()){Voice.clear();Bar.refresh();}
      // Insert the whole phrase exactly once; never pass it to spell correction/learning.
      Local.commit(hint);
     }
     return true;
    });
    desc=id+"，長按："+hint;
   }else{
    FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);
    hp.topMargin=Local.dp(c,3);hp.rightMargin=Local.dp(c,4);k.addView(h,hp);
    if(!id.equals(" ")&&!action)k.setOnLongClickListener(v->{Swipe.longKey(v);KeyPreview.alternate(v,hint);Suggestions.letter(hint);return true;});
   }
  }
  k.setContentDescription(desc);
  if(KeyPreview.printable(id))KeyPreview.bind(k);
  k.setOnClickListener(v->click.run());
  if("delete".equals(id))RepeatDelete.bind(k,click);
  if("☺".equals(id))EmojiGesture.bind(k);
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
     String ch=LETTERS[r].substring(j,j+1),hint=ALT[r].substring(j,j+1).trim();
     FrameLayout k=key(row,ch,hint,10,upper,()->{
      boolean once=shift.upper()&&!shift.locked();
      Suggestions.letter(shift.letter(ch));shift.typed();
      if(once)refresh();
     });
     if(!hint.isEmpty())k.setOnLongClickListener(v->{Swipe.longKey(v);KeyPreview.alternate(v,hint);shift.interrupt();Suggestions.letter(hint);return true;});
     letters.add(k);
    }
    if(r==1)space(row,5);
    if(r==2)key(row,"delete","",15,upper,()->{shift.interrupt();Local.delete();});
   }
   LinearLayout bottom=row(body);
   String[] hints={"","","","","'",""};
   Runnable[] actions={()->Symbols.show(body,anchor,0),Local::dismiss,
    ()->Suggestions.letter(","),()->Local.commit(" "),()->Suggestions.letter("."),Local::enter};
   for(int i=0;i<LABELS.length;i++){
    Runnable action=actions[i];
    FrameLayout k=key(bottom,LABELS[i],hints[i],BOTTOM[i],upper,()->{shift.interrupt();action.run();});
    if(i==2){emojiHint(k);EmojiGesture.bindDual(k);}
    else if(i==4){
     String hint=hints[i];
     k.setOnLongClickListener(v->{Swipe.longKey(v);KeyPreview.alternate(v,hint);shift.interrupt();Suggestions.letter(hint);return true;});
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
   if(shift.locked())icon.setColorFilter(Theme.primaryGreen(arrow.getContext()));else Theme.tint(icon);
   arrow.setContentDescription(shift.locked()?"大寫已鎖定，點一下解除":shift.upper()?"下一個字母大寫":"大寫，連按兩下鎖定");
  }
 }
 static LinearLayout build(View anchor,boolean num,boolean upper){
  Context c=anchor.getContext();
  LinearLayout body=new Swipe.Pad(c);body.setOrientation(LinearLayout.VERTICAL);
  body.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);body.setBackground(Theme.boardBg(c));
  body.setPadding(0,0,0,0);
  fill(body,anchor,num,upper);
  return body;
 }
 static void fill(LinearLayout body,View anchor,boolean num,boolean upper){
  KeyPreview.hide();body.removeAllViews();body.setTag(null);
  if(num)digits(body);
  else new English(body,anchor,upper);
 }
}
