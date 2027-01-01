package tw.nine;

import android.content.*;
import android.os.Build;
import android.text.InputType;
import android.view.inputmethod.*;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import java.util.Objects;
import java.util.Locale;

// No audio capture in the keyboard. Ask Android to switch to an enabled
// one-shot recognition activity first, with an enabled voice IME as fallback.
final class Voice {
 static int serial;
 private static String target,transcript;
 private static int field,type;
 private static String fieldName;
 private static InputConnection owner;
 private static String before,after;
 private static int position=-1;
 static void clear(){serial++;transcript=null;target=null;fieldName=null;owner=null;before=null;after=null;position=-1;}
 static String string(CharSequence s){return s==null?null:s.toString();}
 static int cursor(InputConnection c){
  try{
   if(Build.VERSION.SDK_INT>=31){SurroundingText s=c.getSurroundingText(1,1,0);
    if(s!=null&&s.getOffset()>=0&&s.getSelectionStart()==s.getSelectionEnd())return s.getOffset()+s.getSelectionStart();}
   ExtractedText t=c.getExtractedText(new ExtractedTextRequest(),0);
   if(t!=null&&t.startOffset>=0&&t.selectionStart>=0&&t.selectionStart==t.selectionEnd)return t.startOffset+t.selectionStart;
  }catch(RuntimeException ignored){}
  return -1;
 }
 static boolean begin(EditorInfo e,InputConnection c){
  clear();
  if(e==null||e.packageName==null||c==null||!allowed(e.inputType)||!Local.enabled)return false;
  try{
   CharSequence selection=c.getSelectedText(0);
   if(selection!=null&&selection.length()>0){Bar.toast("請先取消文字選取再使用語音");return false;}
   before=string(c.getTextBeforeCursor(64,0));after=string(c.getTextAfterCursor(64,0));position=cursor(c);
  }catch(RuntimeException unsupported){before=null;after=null;position=-1;}
  target=e.packageName;field=e.fieldId;fieldName=e.fieldName;type=e.inputType;owner=c;
  return true;
 }
 static boolean matches(EditorInfo e){
  return e!=null&&target!=null&&target.equals(e.packageName)&&field==e.fieldId
   &&Objects.equals(fieldName,e.fieldName)&&type==e.inputType&&allowed(e.inputType);
 }
 static boolean safe(InputConnection c){
  if(c==null)return false;
  try{
   CharSequence selected=c.getSelectedText(0);
   if(selected!=null&&selected.length()>0)return false;
   if(before==null||after==null)return c==owner&&position>=0&&cursor(c)==position;
   if(!before.equals(string(c.getTextBeforeCursor(64,0)))||!after.equals(string(c.getTextAfterCursor(64,0))))return false;
   int now=cursor(c);return position<0||now==position;
  }catch(RuntimeException unavailable){return false;}
 }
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
  // Prefer result-returning recognition, since third-party voice keyboards
  // control their own confirmation behavior.
  Intent recognizer=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
  if(recognizer.resolveActivity(Bar.ime.getPackageManager())==null){
   if(!switchVoice(lang)){Bar.toast("請啟用系統語音辨識或語音輸入法");Bar.picker();}
   return;
  }
  if(!begin(e,Local.ic()))return;
  final int ticket=serial;
  Intent intent=new Intent(Bar.ime,Dictation.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
   .putExtra("lang",lang).putExtra("ticket",ticket);
  new Handler(Looper.getMainLooper()).postDelayed(()->{if(current(ticket))clear();},120000);
  try{Bar.ime.startActivity(intent);}
  catch(RuntimeException ex){clear();if(!switchVoice(lang)){Bar.toast("請選擇已啟用的語音輸入法");Bar.picker();}}
 }
 static boolean current(int ticket){return ticket==serial&&target!=null;}
 static void result(int ticket,String text){
  if(!current(ticket))return;
  if(text==null||text.trim().isEmpty()){clear();return;}
  if(transcript!=null)return;
  transcript=text;
  // The recognition activity may return before Android restores the editor.
  // Resume on the IME lifecycle rather than showing a candidate to tap.
  resume();
  new Handler(Looper.getMainLooper()).postDelayed(()->{if(current(ticket))clear();},60000);
 }
 static boolean ready(){return transcript!=null&&Bar.ime!=null&&matches(Bar.ime.getCurrentInputEditorInfo());}
 static void resume(){
  if(target==null||!(Bar.ime instanceof NineIME)||!((NineIME)Bar.ime).voiceEditorActive())return;
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  if(!matches(e)){clear();return;}
  if(transcript==null)return;
  InputConnection c=Local.ic();
  if(!Local.input.isEmpty()||!safe(c)){clear();Bar.toast("輸入位置已變更，未插入語音文字");return;}
  String text=transcript;clear(); // Consume exactly once before committing.
  if(!Local.commit(text))Bar.toast("無法插入語音文字，請重試");
  Bar.refresh();
 }
}
