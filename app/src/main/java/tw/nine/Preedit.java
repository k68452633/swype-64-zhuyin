package tw.nine;
import android.view.inputmethod.InputConnection;
import android.text.InputType;
import android.text.Spanned;
import android.text.Spannable;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.SurroundingText;
import android.os.Build;
import java.util.List;

public final class Preedit {
 private InputConnection owner;
 private String shown="";
 static boolean allowed(int type){
  if((type&InputType.TYPE_MASK_CLASS)!=InputType.TYPE_CLASS_TEXT)return false;
  int v=type&InputType.TYPE_MASK_VARIATION;
  return v!=InputType.TYPE_TEXT_VARIATION_PASSWORD&&v!=InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD&&v!=InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
 }
 // Show only entered keys. The leading candidate resolves each ambiguous group.
 // Tone numbers from the dictionary are never shown unless explicitly typed.
 static String display(String input,List<ZhuyinEngine.Choice> choices){
  if(input.isEmpty())return "";
  String reading=choices.isEmpty()?"":choices.get(0).reading();
  StringBuilder out=new StringBuilder();
  int i=0;
  boolean gap=false;
  for(int j=0;j<input.length();j++){
   char token=input.charAt(j);
   if(Reading.boundary(token)){
    if(ZhuyinEngine.TONES.indexOf(token)>=0)out.append(token);
    gap=true;continue;
   }
   while(i<reading.length()&&!Reading.literal(reading.charAt(i))){
    if(reading.charAt(i)==' ')gap=true;
    i++;
   }
   if(gap&&out.length()>0)out.append('_');
   gap=false;
   char symbol=i<reading.length()?reading.charAt(i++):0;
   if(Reading.literal(token))symbol=token;
   else if(token>='0'&&token<='9'&&(symbol==0||ZhuyinEngine.digitOf(symbol)!=token))symbol=ZhuyinEngine.GROUPS[token-'0'].charAt(0);
   if(Reading.literal(symbol))out.append(symbol);
  }
  return out.toString();
 }
 String shown(){return shown;}
 // Keep only the current composition's reported end. Never search an editor for old text.
 private int reportedEnd=-1;
 private boolean finalized;
 void adopt(InputConnection c,String text){owner=c;shown=text;reportedEnd=-1;finalized=false;}
 void forget(){owner=null;shown="";reportedEnd=-1;finalized=false;}
 void selection(InputConnection c,int from,int to,int start,int end){
  if(owner==null||owner!=c)return;
  int previous=reportedEnd;
  reportedEnd=start>=0&&end-start==shown.length()&&from==end&&to==end?end:-1;
  finalized=start<0&&end<0&&(finalized||(previous>=0&&from==previous&&to==previous));
 }
 void finish(){
  InputConnection c=owner;forget();
  if(c!=null)try{c.finishComposingText();}catch(RuntimeException disconnected){}
 }
 // Editors such as rich-text and cross-platform fields may omit composing
 // spans or return null for getSurroundingText. For an explicit clear, use
 // the composing-text API itself, rather than requiring that optional data.
 private static final class ClearProbe {
  String before;
  int end=-1;
  boolean selected;
  boolean collapsed;
  boolean span;
 }
 private ClearProbe probe(InputConnection c,int count){
  ClearProbe p=new ClearProbe();
  try{CharSequence selected=c.getSelectedText(0);p.selected=selected!=null&&selected.length()!=0;}catch(RuntimeException ignored){}
  if(Build.VERSION.SDK_INT>=31)try{
   SurroundingText around=c.getSurroundingText(count,1,InputConnection.GET_TEXT_WITH_STYLES);
   if(around!=null){
    CharSequence text=around.getText();int a=around.getSelectionStart(),b=around.getSelectionEnd();
    if(a!=b)p.selected=true;
    if(a==b&&a>=0&&a<=text.length()){
     p.collapsed=true;
     p.before=text.subSequence(Math.max(0,a-count),a).toString();
     if(around.getOffset()>=0)p.end=around.getOffset()+a;
     p.span=hasSpan(text,a);
    }
   }
  }catch(RuntimeException ignored){}
  if(!p.span||p.end<0||p.before==null||p.before.length()<shown.length())try{
   android.view.inputmethod.ExtractedTextRequest rq=new android.view.inputmethod.ExtractedTextRequest();
   rq.hintMaxChars=count+2;rq.hintMaxLines=0;rq.flags=InputConnection.GET_TEXT_WITH_STYLES;
   android.view.inputmethod.ExtractedText e=c.getExtractedText(rq,0);
   if(e!=null&&e.text!=null){
    int a=e.selectionStart,b=e.selectionEnd;
    if(a>=0&&b>=0&&a!=b)p.selected=true;
    if(a==b&&a>=0&&a<=e.text.length()){
     p.collapsed=true;p.span|=hasSpan(e.text,a);
     if(p.end<0&&e.startOffset>=0)p.end=e.startOffset+a;
     String before=e.text.subSequence(Math.max(0,a-count),a).toString();
     if(p.before==null||before.length()>p.before.length())p.before=before;
    }
   }
  }catch(RuntimeException ignored){}
  if(!p.span||p.before==null||p.before.length()<shown.length())try{
   CharSequence before=c.getTextBeforeCursor(count,InputConnection.GET_TEXT_WITH_STYLES);
   if(before!=null){p.span|=hasSpan(before,before.length());if(p.before==null||before.length()>p.before.length())p.before=before.toString();}
  }catch(RuntimeException ignored){}
  return p;
 }
 private boolean hasSpan(CharSequence text,int end){
  int begin=end-shown.length();
  if(begin<0||!(text instanceof Spanned))return false;
  Spanned sp=(Spanned)text;
  if(text instanceof Spannable){
   Spannable ss=(Spannable)text;
   if(BaseInputConnection.getComposingSpanStart(ss)==begin&&BaseInputConnection.getComposingSpanEnd(ss)==end)return true;
  }
  int first=Integer.MAX_VALUE,last=-1;
  for(Object span:sp.getSpans(0,text.length(),Object.class)){
   if((sp.getSpanFlags(span)&Spanned.SPAN_COMPOSING)==0)continue;
   first=Math.min(first,sp.getSpanStart(span));last=Math.max(last,sp.getSpanEnd(span));
  }
  return first==begin&&last==end;
 }
 private boolean sameOwner(InputConnection c,boolean departing){return owner==c&&(Local.ic()==c||departing);}
 private boolean sameOwner(InputConnection c){return sameOwner(c,false);}
 // Never delete by the length of the user's keystroke buffer: the editor
 // contains rendered Bopomofo, with syllable separators and different length.
 // If an editor supplies only partial text, use the native composing operation.
 boolean clearActive(InputConnection c){return clearActive(c,false,false);}
 private boolean clearActive(InputConnection c,boolean exiting,boolean departing){
  if(shown.isEmpty())return true;
  if(c==null||!sameOwner(c,departing))return false;
  final String expected=shown;
  int n=expected.length(),count=n+1;
  ClearProbe before=probe(c,count);
  if(before.selected||!sameOwner(c,departing)||!expected.equals(shown))return false;
  if(exiting){
   // A stale connection cannot be used on suffix evidence alone. Require the
   // actual composing span from that old connection, at the expected cursor.
   boolean exact=before.before!=null&&before.before.endsWith(expected);
   boolean anchored=before.end>=n&&reportedEnd==before.end;
   if(finalized||!exact||(reportedEnd>=0&&before.end>=0&&!anchored))return false;
   if(departing&&!before.span)return false;
   // Active editor with no styled span: allow native empty-composition only
   // when the cursor is confirmed collapsed and the exact preview is present.
   if(!before.span&&!anchored&&!before.collapsed)return false;
  }
  if(before.before!=null&&!before.before.isEmpty()){
   String actual=before.before;
   if(actual.length()>=n?!actual.endsWith(expected):!expected.endsWith(actual))return false;
  }
  if(before.end>=0&&before.end<n)return false;
  // A callback might be stale, but never use a mismatched range for recovery.
  boolean bounded=before.before!=null&&before.before.endsWith(expected)&&before.end>=n&&
    (before.span||reportedEnd==before.end);
  boolean batch=false,cleared=false;
  try{
   batch=c.beginBatchEdit();
   if(!sameOwner(c,departing)||!expected.equals(shown))return false;
   // The app owns the live composing span. Empty composition clears it without
   // walking backwards through previously committed words.
   cleared=c.setComposingText("",1);
   if(!cleared&&bounded&&sameOwner(c,departing)&&(!departing||before.span))cleared=c.commitText("",1);
  }catch(RuntimeException unavailable){return false;}
  finally{if(batch)try{c.endBatchEdit();}catch(RuntimeException ignored){}}
  if(!cleared||!sameOwner(c,departing)||!expected.equals(shown))return false;
  ClearProbe after=probe(c,count);
  if(after.selected||!sameOwner(c,departing))return false;
  // Some editors acknowledge an empty composition but silently leave a
  // finalized preview. Retry only when the exact same absolute range is
  // independently confirmed and was known to be the active composition.
  if(before.end>=0&&after.end==before.end&&after.before!=null&&after.before.endsWith(expected)){
   if(!bounded||!sameOwner(c,departing)||(departing&&!after.span))return false;
   boolean retryBatch=false;
   try{
    retryBatch=c.beginBatchEdit();
    if(!sameOwner(c,departing)||!c.setComposingRegion(before.end-n,before.end)||!sameOwner(c,departing)||!c.commitText("",1))return false;
   }catch(RuntimeException unavailable){return false;}
   finally{if(retryBatch)try{c.endBatchEdit();}catch(RuntimeException ignored){}}
   ClearProbe check=probe(c,count);
   if(check.end==before.end&&check.before!=null&&check.before.endsWith(expected))return false;
  }
  forget();
  try{c.finishComposingText();}catch(RuntimeException ignored){}
  return true;
 }
 // Attempt once before the field lifecycle ends. A distinct old connection
 // is usable only while it still exposes its original live composing span.
 // Never redirect a deletion to the newly focused editor or retry later.
 void cancel(InputConnection current,InputConnection previous){
  InputConnection c=owner;
  if(c==null||shown.isEmpty()){forget();return;}
  if(c!=previous){forget();return;}
  boolean departing=c!=current;
  try{clearActive(c,true,departing);}
  catch(RuntimeException disconnected){}
  finally{finish();}
 }
 void show(InputConnection c,String text){
  if(c==null||owner!=c)forget();
  if(c==null||text.equals(shown))return;
  if(text.isEmpty()){
   if(owner!=null){forget();c.commitText("",1);c.finishComposingText();}
   return;
  }
  if(c.setComposingText(text,1))adopt(c,text);
 }
 boolean replace(InputConnection c,String text){
  if(c==null)return false;
  if(owner!=null&&owner!=c){forget();return false;}
  if(!c.commitText(text,1))return false;
  forget();return true;
 }
 int movedStart(InputConnection c,int oldStart,int oldEnd,int from,int to,int start,int end){
  if(owner==null||owner!=c||shown.isEmpty()||from<0||to<0)return -1;
  // Some editors report loss of composition together with the tap.
  // Accept only a direct move from the previously acknowledged end.
  if(start<0&&end<0&&reportedEnd>=shown.length()&&oldStart==reportedEnd&&oldEnd==reportedEnd){
   end=reportedEnd;start=end-shown.length();
  }
  if(start<0||end-start!=shown.length()||(reportedEnd>=0&&reportedEnd!=end))return -1;
  return from==end&&to==end?-1:start;
 }
}
