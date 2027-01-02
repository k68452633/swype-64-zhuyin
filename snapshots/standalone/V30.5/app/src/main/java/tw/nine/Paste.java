package tw.nine;

import android.content.*;
import android.view.inputmethod.InputConnection;

// The clipboard is read only by the explicit button click. Ignore URI and
// Intent items. Do not open providers or store clip contents in the keyboard.
final class Paste {
 interface Source { CharSequence read(); }
 static String text(Source source){
  CharSequence data=source.read();
  return data==null||data.length()==0?null:data.toString();
 }
 static void tap(){
  if(Bar.ime==null||!Local.input.isEmpty())return;
  SelectAll.clear(true);
  Correction.clear(true);
  InputConnection target=Local.ic();
  if(target==null)return;
  try{
   String value=text(()->{
    ClipboardManager manager=(ClipboardManager)Bar.ime.getSystemService(Context.CLIPBOARD_SERVICE);
    ClipData clip=manager==null?null:manager.getPrimaryClip();
    return clip==null||clip.getItemCount()==0?null:clip.getItemAt(0).getText();
   });
   if(value==null){Bar.toast("剪貼簿沒有可貼上的文字");return;}
   if(target!=Local.ic()||!Local.input.isEmpty())return;
   if(Local.enabled){
    RepeatDelete.cancelAll();
    QuickAdd.clear(true);Suggestions.clear(true);
   }
   if(!target.commitText(value,1))Bar.toast("這個欄位無法貼上");
  }catch(RuntimeException unavailable){Bar.toast("無法貼上剪貼簿文字");}
 }
}
