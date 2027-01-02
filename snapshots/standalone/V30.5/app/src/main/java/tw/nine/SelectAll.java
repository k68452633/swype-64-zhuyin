package tw.nine;

import android.os.Build;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.inputmethod.*;
import android.widget.TextView;

/** Selection tools only act on an independently verified range in the current editor. */
final class SelectAll {
 private static final class Range {
  final InputConnection owner;
  final int start,end;
  final String text;
  Range(InputConnection owner,int start,int end,String text){
   this.owner=owner;this.start=start;this.end=end;this.text=text;
  }
  boolean same(Range other){
   return other!=null&&owner==other.owner&&start==other.start&&end==other.end&&text.equals(other.text);
  }
 }
 private static Range selected;
 private static boolean editing;

 static void clear(boolean refresh){
  if(selected==null)return;
  selected=null;
  if(refresh)Bar.refresh();
 }
 private static boolean allowed(){
  EditorInfo e=Bar.ime==null?null:Bar.ime.getCurrentInputEditorInfo();
  return Build.VERSION.SDK_INT>=29&&Local.enabled&&Local.input.isEmpty()&&e!=null&&Preedit.allowed(e.inputType);
 }
 private static Range range(InputConnection target,String value,CharSequence source,int offset,int a,int b){
  int start=Math.min(a,b),end=Math.max(a,b);
  if(source==null||offset<0||start<0||end>source.length()||end-start!=value.length()
   ||(long)offset+end>Integer.MAX_VALUE||!value.contentEquals(source.subSequence(start,end)))return null;
  return new Range(target,offset+start,offset+end,value);
 }
 private static Range read(InputConnection target){
  if(!allowed()||target==null||target!=Local.ic())return null;
  CharSequence text=target.getSelectedText(0);
  if(text==null||text.length()==0)return null;
  String value=text.toString();
  // Verify both the exact selection bounds and its UTF-16 text. Accept a
  // surrounding/extracted window with a nonzero absolute offset.
  if(Build.VERSION.SDK_INT>=31)try{
   SurroundingText s=target.getSurroundingText(1,1,0);
   if(s!=null){
    Range r=range(target,value,s.getText(),s.getOffset(),s.getSelectionStart(),s.getSelectionEnd());
    if(r!=null)return r;
   }
  }catch(RuntimeException unsupported){/* Try standard extracted text below. */}
  ExtractedTextRequest rq=new ExtractedTextRequest();
  rq.hintMaxChars=value.length();rq.hintMaxLines=0;
  ExtractedText e=target.getExtractedText(rq,0);
  return e==null?null:range(target,value,e.text,e.startOffset,e.selectionStart,e.selectionEnd);
 }
 private static void activate(Range range){
  if(range==null){clear(true);return;}
  if(selected!=null&&selected.same(range))return;
  RepeatDelete.cancelAll();CandidatePanel.close();CandidateMenu.close();Marks.close();
  // Local.selection separately retires an ordinary correction when the
  // selection changes. Do not discard a suspended CursorEdit draft here.
  QuickAdd.clear(false);Suggestions.clear(false);
  if(Voice.ready())Voice.clear();
  selected=range;Bar.refresh();
 }
 static void selection(int a,int b,int composing){
  if(editing)return;
  if(!allowed()||composing>=0){clear(true);return;}
  // Do not read the editor on ordinary cursor movements. When a selection
  // exists, independently verify it even if callbacks arrive out of order.
  if(selected==null&&(a<0||b<0||a==b))return;
  try{activate(read(Local.ic()));}
  catch(RuntimeException unavailable){clear(true);}
 }
 static boolean active(){
  return selected!=null&&selected.owner==Local.ic()&&allowed();
 }
 static void render(Bar b){
  if(active()){
   Range range=selected;
   TextView t=Local.button(b,"简体",0,15,()->convert(range));
   t.setContentDescription("轉換為簡體中文");
  }else Bar.icon(b,"select_all","全選",0,SelectAll::tap);
 }
 static void renderCopy(Bar b){
  Range range=selected;
  Bar.icon(b,"copy","複製",0,()->copy(range));
 }
 private static boolean current(Range range){
  return range!=null&&selected==range&&active();
 }
 private static boolean checked(Range range){
  if(!current(range))return false;
  if(!range.same(read(range.owner))){clear(true);Bar.toast("文字選取已變更，請重新選取");return false;}
  return current(range);
 }
 // Only a deliberate tap writes plain text; copying keeps the selection.
 private static void copy(Range range){
  try{
   if(!checked(range))return;
   ClipboardManager manager=(ClipboardManager)Bar.ime.getSystemService(Context.CLIPBOARD_SERVICE);
   if(manager==null){Bar.toast("無法複製文字");return;}
   manager.setPrimaryClip(ClipData.newPlainText("",range.text));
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
   Correction.clear(false);
   activate(read(target));
  }catch(RuntimeException unavailable){Bar.toast("這個欄位無法全選");}
  finally{Bar.refresh();}
 }
 private static void convert(Range range){
  if(!current(range))return;
  InputConnection target=range.owner;
  boolean batch=false;
  editing=true;
  try{
   if(!checked(range))return;
   String result=Han.convert(range.text);
   batch=target.beginBatchEdit();
   if(!checked(range))return;
   // Replace just the verified selected range. If unchanged, move to
   // its absolute end rather than the length of the selected substring.
   if(result.equals(range.text)){
    if(!target.setSelection(range.end,range.end))Bar.toast("這個欄位無法取消選取");
   }else if(!target.commitText(result,1))Bar.toast("這個欄位無法轉換");
  }catch(RuntimeException unavailable){Bar.toast("無法轉換文字");}
  finally{
   if(batch)try{target.endBatchEdit();}catch(RuntimeException ignored){}
   clear(false);editing=false;Bar.refresh();
  }
 }
 private static final class Han {
  static String convert(String text){
   return android.icu.text.Transliterator.getInstance("Traditional-Simplified").transliterate(text);
  }
 }
}
