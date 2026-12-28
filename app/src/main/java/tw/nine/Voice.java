package tw.nine;

import android.content.*;
import android.os.Build;
import android.text.InputType;
import android.view.inputmethod.*;
import android.widget.*;
import android.view.Gravity;
import java.util.Locale;

// No audio capture in the keyboard. Ask Android to switch to an enabled
// voice IME, with a one-shot recognition activity as a second option.
final class Voice {
 static int serial;
 private static String target,transcript;
 private static int field;
 static void clear(){serial++;transcript=null;target=null;}
 static boolean allowed(int type){
  int cls=type&InputType.TYPE_MASK_CLASS;
  if(cls==InputType.TYPE_CLASS_TEXT)return Preedit.allowed(type);
  if(cls==InputType.TYPE_CLASS_NUMBER)return (type&InputType.TYPE_MASK_VARIATION)!=InputType.TYPE_NUMBER_VARIATION_PASSWORD;
  return cls==InputType.TYPE_CLASS_PHONE;
 }
 static int rank(String mode,String language,String wanted){
  if(!"voice".equalsIgnoreCase(mode))return -1;
  String tag=language==null?"":language.toLowerCase(Locale.ROOT).replace('_','-');
  String goal=wanted.toLowerCase(Locale.ROOT);
  if(tag.equals(goal))return 5;
  if(goal.startsWith("zh")&&(tag.startsWith("zh-hant")||tag.startsWith("zh-tw")))return 4;
  if(tag.equals(goal.substring(0,2)))return 3;
  if(tag.isEmpty()||tag.equals("und"))return 2;
  return tag.startsWith(goal.substring(0,2)+"-")?1:0;
 }
 @SuppressWarnings("deprecation")
 static boolean switchVoice(String lang){
  if(Build.VERSION.SDK_INT<28)return false;
  try{
   InputMethodManager imm=(InputMethodManager)Bar.ime.getSystemService(Context.INPUT_METHOD_SERVICE);
   InputMethodSubtype chosen=null;String id=null;int best=-1;
   for(InputMethodInfo info:imm.getEnabledInputMethodList()){
    if(info.getPackageName().equals(Bar.ime.getPackageName()))continue;
    for(InputMethodSubtype sub:imm.getEnabledInputMethodSubtypeList(info,true)){
     String tag=sub.getLanguageTag();
     if(tag==null||tag.isEmpty())tag=sub.getLocale();
     int score=rank(sub.getMode(),tag,lang);
     if(score>best){best=score;id=info.getId();chosen=sub;}
    }
   }
   if(chosen!=null){Bar.ime.switchInputMethod(id,chosen);return true;}
  }catch(RuntimeException unavailable){}
  return false;
 }
 static void start(String lang){
  if(Bar.ime==null)return;
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  if(e==null||!allowed(e.inputType)){Bar.toast("此欄位不使用語音輸入");return;}
  if(!Local.flush())return;
  QuickAdd.clear(true);Local.dismiss();clear();
  if(switchVoice(lang))return;
  if(e.packageName==null||!Local.enabled){Bar.picker();return;}
  target=e.packageName;field=e.fieldId;
  Intent intent=new Intent(Bar.ime,Dictation.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
   .putExtra("lang",lang).putExtra("ticket",serial);
  try{Bar.ime.startActivity(intent);}
  catch(RuntimeException ex){clear();Bar.toast("請選擇已啟用的語音輸入法");Bar.picker();}
 }
 static boolean current(int ticket){return ticket==serial&&target!=null;}
 static void result(int ticket,String text){
  if(!current(ticket))return;
  if(text==null||text.trim().isEmpty()){clear();return;}
  transcript=text;
  new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{
   if(current(ticket)){clear();Bar.refresh();}
  },60000);
  Bar.refresh();
 }
 static boolean ready(){
  if(transcript==null||Bar.ime==null)return false;
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  return e!=null&&target!=null&&target.equals(e.packageName)&&field==e.fieldId&&allowed(e.inputType);
 }
 static void render(Bar b){
  final int ticket=serial;
  String text=transcript;
  if(text==null)return;
  Context context=b.getContext();
  HorizontalScrollView scroll=new HorizontalScrollView(context);
  scroll.setFillViewport(true);
  scroll.setHorizontalScrollBarEnabled(true);
  scroll.setBackgroundColor(Theme.activeTagBg(context));
  TextView preview=new TextView(context);
  preview.setText(text);preview.setSingleLine(true);
  preview.setEllipsize(null);
  preview.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  preview.setTextSize(17);preview.setTextColor(Theme.voiceInk(context));
  KeyPanel.feedback(preview,Theme.activeTagBg(context));
  int pad=Local.dp(context,12);preview.setPadding(pad,0,pad,0);
  preview.setOnClickListener(v->{
   if(current(ticket)&&ready()&&Local.input.isEmpty()&&Local.commit(text))clear();
   Bar.refresh();
  });
  scroll.addView(preview,new FrameLayout.LayoutParams(-2,-1));
  b.addView(scroll,new LinearLayout.LayoutParams(b.zh?0:Local.dp(context,116),-1,b.zh?1:0));
  Local.button(b,"取消",b.zh?54:48,15,()->{if(current(ticket))clear();Bar.refresh();});
 }
}
