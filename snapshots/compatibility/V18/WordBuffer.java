package tw.nine;
import android.view.inputmethod.InputConnection;

// Only our own current English word may be replaced. No delete-and-retype.
final class WordBuffer {
 String text="";
 InputConnection owner;
 void forget(){owner=null;text="";}
 void finish(InputConnection current){
  InputConnection old=owner;forget();
  if(old!=null&&old==current)old.finishComposingText();
 }
 boolean type(InputConnection ic,String letter){
  if(owner!=ic)forget();
  if(ic==null)return false;
  if(text.length()+letter.length()>LatinTerms.MAX){finish(ic);return ic.commitText(letter,1);}
  String value=text+letter;
  if(!ic.setComposingText(value,1)){finish(ic);return ic.commitText(letter,1);}
  text=value;owner=ic;return true;
 }
 boolean erase(InputConnection ic){
  if(ic==null||owner!=ic||text.isEmpty())return false;
  String next=text.substring(0,text.length()-1);
  boolean ok=next.isEmpty()?ic.commitText("",1):ic.setComposingText(next,1);
  if(!ok){finish(ic);return false;}
  if(next.isEmpty())forget();else text=next;
  return true;
 }
 boolean matches(InputConnection ic,String expected){
  if(ic==null||ic!=owner||!text.equals(expected)||expected.isEmpty())return false;
  CharSequence before=ic.getTextBeforeCursor(expected.length(),0);
  CharSequence sel=ic.getSelectedText(0);
  return before!=null&&expected.contentEquals(before)&&(sel==null||sel.length()==0);
 }
 boolean replace(InputConnection ic,String expected,String word){
  if(ic==null||ic!=owner||!text.equals(expected)||expected.isEmpty())return false;
  if(!matches(ic,expected)){finish(ic);return false;}
  if(!ic.commitText(word,1)){finish(ic);return false;}
  forget();return true;
 }
}
