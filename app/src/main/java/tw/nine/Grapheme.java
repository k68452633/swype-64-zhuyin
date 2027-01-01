package tw.nine;
import android.icu.text.BreakIterator;
import android.view.inputmethod.InputConnection;
import java.util.Locale;
/** Delete one extended grapheme cluster before a collapsed cursor. */
final class Grapheme {
 static int length(String text){
  if(text.isEmpty())return 0;
  BreakIterator boundaries=BreakIterator.getCharacterInstance(Locale.ROOT);
  boundaries.setText(text);boundaries.last();
  int start=boundaries.previous();
  return start==BreakIterator.DONE?Character.charCount(text.codePointBefore(text.length())):text.length()-start;
 }
 static boolean erase(InputConnection c){
  try{
   CharSequence raw=c.getTextBeforeCursor(2048,0);
   if(raw!=null&&raw.length()>0){
    String text=raw.toString();int n=length(text);
    // If the entire returned window is one cluster, its beginning is unknown.
    if(n>0&&(n<text.length()||text.length()<2048)&&c.deleteSurroundingText(n,0))return true;
   }
  }catch(RuntimeException unavailable){}
  try{return c.deleteSurroundingTextInCodePoints(1,0);}catch(RuntimeException unavailable){return false;}
 }
}
