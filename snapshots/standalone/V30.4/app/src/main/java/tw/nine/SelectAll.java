package tw.nine;

import android.os.Build;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.inputmethod.*;
import android.widget.TextView;

/** Full selection is delegated to the editor; conversion only replaces a verified selection. */
final class SelectAll {
 private static InputConnection owner;
 private static String selected;
 private static boolean editing;

 static void clear(boolean refresh){
  if(owner==null)return;
  owner=null;selected=null;
  if(refresh)Bar.refresh();
 }
 private static boolean allowed(){
  EditorInfo e=Bar.ime==null?null:Bar.ime.getCurrentInputEditorInfo();
  return Build.VERSION.SDK_INT>=29&&Local.enabled&&Local.input.isEmpty()&&e!=null&&Preedit.allowed(e.inputType);
 }
 private static String read(InputConnection target){
  if(!allowed()||target==null||target!=Local.ic())return null;
  CharSequence text=target.getSelectedText(0);
  if(text==null||text.length()==0)return null;
  // Confirm that a truncated result or a partial selection cannot replace a whole field.
  ExtractedTextRequest rq=new ExtractedTextRequest();
  rq.hintMaxChars=text.length();rq.hintMaxLines=0;
  ExtractedText e=target.getExtractedText(rq,0);
  if(e!=null&&e.text!=null&&e.startOffset==0&&Math.min(e.selectionStart,e.selectionEnd)==0
   &&Math.max(e.selectionStart,e.selectionEnd)==text.length()
   &&e.text.length()==text.length()&&text.toString().contentEquals(e.text))return text.toString();
  if(Build.VERSION.SDK_INT>=31){
   SurroundingText s=target.getSurroundingText(1,1,0);
   if(s!=null&&s.getOffset()==0&&Math.min(s.getSelectionStart(),s.getSelectionEnd())==0
    &&Math.max(s.getSelectionStart(),s.getSelectionEnd())==text.length()
    &&s.getText().length()==text.length()&&text.toString().contentEquals(s.getText()))return text.toString();
  }
  return null;
 }
 static void selection(int a,int b,int composing){
  if(editing||owner==null)return;
  if(owner!=Local.ic()||composing>=0||!Local.input.isEmpty()){clear(true);return;}
  if(Math.min(a,b)!=0||Math.max(a,b)!=selected.length()){
   // App callbacks may be queued behind selectAll/commit.
   try{if(!selected.equals(read(owner)))clear(true);}
   catch(RuntimeException unavailable){clear(true);}
  }
 }
 static boolean render(Bar b){
  if(owner!=null&&owner==Local.ic()&&selected!=null&&allowed()){
   TextView t=Local.button(b,"简体",0,15,SelectAll::convert);
   t.setContentDescription("轉換為簡體中文");
   return true;
  }
  Bar.icon(b,"select_all","全選",0,SelectAll::tap);
  return false;
 }
 // Only a deliberate tap writes plain text to the Android clipboard.
 // Keep the verified selection so the user can also convert it if desired.
 static void copy(){
  InputConnection target=owner;
  String original=selected;
  if(target==null||original==null||!allowed()){clear(true);return;}
  try{
   if(!original.equals(read(target))||target!=Local.ic()){
    clear(true);Bar.toast("文字選取已變更，請重新全選");return;
   }
   ClipboardManager manager=(ClipboardManager)Bar.ime.getSystemService(Context.CLIPBOARD_SERVICE);
   if(manager==null){Bar.toast("無法複製文字");return;}
   manager.setPrimaryClip(ClipData.newPlainText("",original));
   if(Build.VERSION.SDK_INT<33)Bar.toast("已複製");
  }catch(RuntimeException unavailable){Bar.toast("無法複製文字");}
 }
 static void tap(){
  if(Bar.ime==null||!Local.enabled||!Local.input.isEmpty())return;
  InputConnection target=Local.ic();
  if(target==null)return;
  clear(false);
  try{
   if(!target.performContextMenuAction(android.R.id.selectAll)){
    Bar.toast("這個欄位無法全選");return;
   }
   if(target!=Local.ic())return;
   RepeatDelete.cancelAll();
   Correction.clear(false);
   QuickAdd.clear(false);
   Suggestions.clear(false);
   String value=read(target);
   if(value!=null){owner=target;selected=value;}
  }catch(RuntimeException unavailable){Bar.toast("這個欄位無法全選");}
  finally{Bar.refresh();}
 }
 private static void convert(){
  InputConnection target=owner;
  String original=selected;
  if(target==null||original==null||!allowed()){clear(true);return;}
  boolean batch=false;
  editing=true;
  try{
   if(!original.equals(read(target))){clear(false);Bar.toast("文字選取已變更，請重新全選");return;}
   String result=Han.convert(original);
   if(target!=Local.ic()||!original.equals(read(target))){clear(false);return;}
   batch=target.beginBatchEdit();
   // commitText(text,1) replaces the selection and positions the cursor at its end.
   // If the text is already simplified, preserve it unchanged and collapse selection.
   if(result.equals(original)){
    if(!target.setSelection(original.length(),original.length()))Bar.toast("這個欄位無法取消選取");
   }else if(!target.commitText(result,1))Bar.toast("這個欄位無法轉換");
  }catch(RuntimeException unavailable){clear(false);Bar.toast("無法轉換文字");}
  finally{
   if(batch)try{target.endBatchEdit();}catch(RuntimeException ignored){}
   clear(false);editing=false;Bar.refresh();
  }
 }
 // Public Android ICU API, available from Android 10 (API 29).
 private static final class Han {
  static String convert(String text){
   return android.icu.text.Transliterator.getInstance("Traditional-Simplified").transliterate(text);
  }
 }
}
