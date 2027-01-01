package tw.nine;

import android.os.Build;
import android.os.SystemClock;
import android.view.inputmethod.*;
import android.widget.TextView;

/** One field, one verified range. Never search the editor for matching text. */
final class CursorEdit {
 private static CursorEdit pending;
 private static boolean editing;
 private final InputConnection owner;
 private final String keys,preview,word;
 private final int at,from,to;
 private final long expires;
 private final Runnable expire=()->{if(this==pending)clear(true);};

 private CursorEdit(InputConnection c,String source,String display,String text,int start,int a,int b){
  owner=c;keys=source;preview=display;word=text;at=start;from=a;to=b;
  expires=SystemClock.uptimeMillis()+15000;
 }
 private static boolean allowed(){
  EditorInfo e=Bar.ime==null?null:Bar.ime.getCurrentInputEditorInfo();
  return Local.enabled&&e!=null&&Suggestions.allowed(e.inputType,e.imeOptions);
 }
 static void clear(boolean refresh){
  if(pending==null)return;
  if(Bar.current!=null)Bar.current.removeCallbacks(pending.expire);
  pending=null;
  if(refresh)Bar.refresh();
 }
 static void selection(int a,int b,int cs){
  CursorEdit p=pending;
  if(p==null||editing)return;
  if(p.owner!=Local.ic()||cs>=0||(!p.word.isEmpty()&&(a!=p.from||b!=p.to)))clear(true);
 }
 static void render(Bar bar){
  CursorEdit p=pending;
  if(p==null||p.owner!=Local.ic()||!Local.input.isEmpty())return;
  if(!p.word.isEmpty())Bar.icon(bar,"undo","復原自動選字",40,p::restore);
  else{
   TextView t=Local.button(bar,"↶ "+p.preview,92,14,p::restore);
   t.setEllipsize(android.text.TextUtils.TruncateAt.END);
   t.setContentDescription("恢復暫存注音 "+p.preview);
   KeyPanel.feedback(t,Theme.undoBg(bar.getContext()));
  }
 }
 private static int map(int x,int start,int end,int size){
  if(x<=start)return x;
  if(x>=end)return x-(end-start)+size;
  return start+size;
 }
 // Absolute UTF-16 positions, including newlines and surrogate pairs.
 private static boolean matches(InputConnection c,int a,int b,int start,String expected){
  int before=Math.max(0,Math.min(a,b)-start);
  int after=Math.max(0,start+expected.length()-Math.max(a,b));
  if(before>4096||after>4096||Math.abs(a-b)>4096)return false;
  CharSequence text;
  int offset;
  if(Build.VERSION.SDK_INT>=31){
   SurroundingText s=c.getSurroundingText(before+1,after+1,0);
   if(s!=null&&s.getOffset()>=0){
    offset=s.getOffset();text=s.getText();
    return offset+s.getSelectionStart()==a&&offset+s.getSelectionEnd()==b
      &&same(text,start-offset,expected);
   }
  }
  ExtractedTextRequest r=new ExtractedTextRequest();
  r.hintMaxChars=before+after+Math.abs(a-b)+8;
  ExtractedText e=c.getExtractedText(r,0);
  return e!=null&&e.startOffset>=0&&e.startOffset+e.selectionStart==a
    &&e.startOffset+e.selectionEnd==b&&same(e.text,start-e.startOffset,expected);
 }
 private static boolean same(CharSequence text,int pos,String value){
  return text!=null&&pos>=0&&pos<=text.length()-value.length()
    &&value.contentEquals(text.subSequence(pos,pos+value.length()));
 }
 static boolean move(int oldA,int oldB,int a,int b,int cs,int ce){
  if(editing)return true;
  if(Local.input.isEmpty()||Local.keyboardPreview)return false;
  InputConnection c=Local.ic();
  Preedit span=Local.preview;
  int start=span.movedStart(c,oldA,oldB,a,b,cs,ce);
  if(start<0)return false;
  String source=Local.input,display=span.shown();
  CursorMode mode=Pulse.cursorMode;
  String text="";
  if(mode==CursorMode.FIRST||mode==CursorMode.UNDO){
   // A prefix-only suggestion must not discard the remaining keystrokes.
   ZhuyinEngine.Choice first=Local.choices.isEmpty()?null:Local.choices.get(0);
   if(first!=null&&!first.corrected&&first.consumed()==source.length())text=first.word();
   else mode=CursorMode.SAVE;
  }
  if(mode==CursorMode.FOLLOW&&a!=b)mode=CursorMode.SAVE;
  int end=start+display.length();
  int x=map(a,start,end,text.length()),y=map(b,start,end,text.length());
  boolean batch=false,follow=false;
  editing=true;
  try{
   Correction.clear(false);QuickAdd.clear(false);Suggestions.clear(false);
   if(mode==CursorMode.ORIGINAL||(mode==CursorMode.SAVE&&!allowed()))return true;
   batch=c.beginBatchEdit();
   if(!matches(c,a,b,start,display)||c!=Local.ic()||!source.equals(Local.input))return true;
   // The app may have removed its span after sending the selection event.
   // Re-mark the verified range before replacement to avoid writing at the tap.
   if(!c.setComposingRegion(start,end))return true;
   if(!span.replace(c,text))return true;
   boolean positioned=c.setSelection(x,y);
   if(!positioned){
    if(mode==CursorMode.FOLLOW)mode=CursorMode.SAVE;
    if(mode==CursorMode.UNDO)return true;
   }
   if(mode==CursorMode.FOLLOW){
    follow=c.setComposingText(display,1);
    if(follow)span.adopt(c,display);
    else mode=CursorMode.SAVE;
   }
   if((mode==CursorMode.SAVE||mode==CursorMode.UNDO)&&allowed()&&Bar.current!=null){
    pending=new CursorEdit(c,source,display,text,start,x,y);
    if(mode==CursorMode.UNDO)Bar.current.postDelayed(pending.expire,15000);
   }
   return true;
  }catch(RuntimeException unavailable){return true;}
  finally{
   if(!follow){span.finish();Local.input="";}
   if(batch)try{c.endBatchEdit();}catch(RuntimeException disconnected){clear(false);}
   editing=false;
   Local.update();
  }
 }
 private void restore(){
  if(this!=pending||editing)return;
  if(owner!=Local.ic()||!allowed()||!Local.input.isEmpty()){clear(true);return;}
  boolean batch=false,marked=false;
  editing=true;
  try{
   batch=owner.beginBatchEdit();
   if(!word.isEmpty()){
    if(SystemClock.uptimeMillis()>=expires||!matches(owner,from,to,at,word)
      ||owner!=Local.ic()||!owner.setComposingRegion(at,at+word.length())){
     clear(true);Bar.toast("文字或游標已改變，無法復原");return;
    }
    marked=true;
   }else{
    CharSequence selected=owner.getSelectedText(0);
    if(selected!=null&&selected.length()>0){Bar.toast("請先點選插入位置");return;}
   }
   if(!owner.setComposingText(preview,1)){clear(true);return;}
   marked=false;
   clear(false);
   Local.preview.adopt(owner,preview);
   Local.input=keys;
   Local.update();
  }catch(RuntimeException unavailable){clear(true);}
  finally{
   try{if(marked)owner.finishComposingText();}catch(RuntimeException ignored){}
   try{if(batch)owner.endBatchEdit();}catch(RuntimeException ignored){}
   editing=false;
  }
 }
}
