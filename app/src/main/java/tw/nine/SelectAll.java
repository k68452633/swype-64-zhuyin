package tw.nine;

import android.view.inputmethod.InputConnection;

/** Delegate selection to the focused editor so even long documents can be selected. */
final class SelectAll {
 static void tap(){
  if(Bar.ime==null||!Local.enabled||!Local.input.isEmpty())return;
  InputConnection target=Local.ic();
  if(target==null)return;
  try{
   if(!target.performContextMenuAction(android.R.id.selectAll)){
    Bar.toast("這個欄位無法全選");
    return;
   }
   if(target!=Local.ic())return;
   RepeatDelete.cancelAll();
   Correction.clear(false);
   QuickAdd.clear(false);
   Suggestions.clear(false);
   Bar.refresh();
  }catch(RuntimeException unavailable){Bar.toast("這個欄位無法全選");}
 }
}
