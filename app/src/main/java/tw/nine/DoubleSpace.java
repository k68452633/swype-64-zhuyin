package tw.nine;
import android.os.SystemClock;
import android.view.inputmethod.*;

/** Convert only a verified second, rapid space immediately after a committed Han character. */
final class DoubleSpace {
 static final long WINDOW=450;
 static InputConnection owner;
 static long at;
 static String before,after;
 static int cursor;
 static void clear(){owner=null;before=after=null;at=0;cursor=-1;}
 static String str(CharSequence s){return s==null?null:s.toString();}
 static boolean han(String s){return s!=null&&!s.isEmpty()&&Character.UnicodeScript.of(s.codePointBefore(s.length()))==Character.UnicodeScript.HAN;}
 static boolean collapsed(InputConnection c){CharSequence s=c.getSelectedText(0);return s==null||s.length()==0;}
 static boolean verify(InputConnection c){
  try{return c!=null&&c==owner&&collapsed(c)&&before!=null&&after!=null
    &&before.equals(str(c.getTextBeforeCursor(64,0)))&&after.equals(str(c.getTextAfterCursor(64,0)))
    &&(cursor<0||Voice.cursor(c)==cursor);
  }catch(RuntimeException e){return false;}
 }
 static void selection(){if(owner!=null&&!verify(Local.ic()))clear();}
 static void space(){
  if(!Local.input.isEmpty()){clear();Local.flush(true);return;}
  InputConnection c=Local.ic();if(c==null)return;
  long now=SystemClock.uptimeMillis();
  EditorInfo e=Bar.ime==null?null:Bar.ime.getCurrentInputEditorInfo();
  boolean permitted=Local.mode==PanelMode.ZHUYIN&&e!=null&&Preedit.allowed(e.inputType);
  if(permitted&&now-at<=WINDOW&&verify(c)){
   clear();c.beginBatchEdit();
   try{
    if(c.deleteSurroundingText(1,0)){
     if(!Local.commit("。"))c.commitText(" ",1);
    }else Local.commit(" ");
   }finally{c.endBatchEdit();}
   return;
  }
  clear();
  boolean arm=false;
  if(permitted)try{arm=collapsed(c)&&han(str(c.getTextBeforeCursor(64,0)));}catch(RuntimeException ignored){}
  if(!Local.commit(" ")||!arm||c!=Local.ic())return;
  try{
   String b=str(c.getTextBeforeCursor(64,0)),a=str(c.getTextAfterCursor(64,0));
   if(b!=null&&a!=null&&b.endsWith(" ")&&han(b.substring(0,b.length()-1))&&collapsed(c)){
    owner=c;before=b;after=a;cursor=Voice.cursor(c);at=now;
   }
  }catch(RuntimeException ignored){clear();}
 }
}
