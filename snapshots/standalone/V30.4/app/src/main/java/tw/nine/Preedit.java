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
 void adopt(InputConnection c,String text){owner=c;shown=text;reportedEnd=-1;}
 void forget(){owner=null;shown="";reportedEnd=-1;}
 void selection(InputConnection c,int from,int to,int start,int end){
  if(owner==null||owner!=c)return;
  reportedEnd=start>=0&&end-start==shown.length()&&from==end&&to==end?end:-1;
 }
 void finish(){
  InputConnection c=owner;forget();
  if(c!=null)try{c.finishComposingText();}catch(RuntimeException disconnected){}
 }
 private boolean verified(InputConnection c){
  int n=shown.length();
  CharSequence text;
  int end;
  if(Build.VERSION.SDK_INT>=31){
   SurroundingText around=c.getSurroundingText(n+1,1,InputConnection.GET_TEXT_WITH_STYLES);
   if(around==null||around.getSelectionStart()!=around.getSelectionEnd())return false;
   text=around.getText();
   end=around.getSelectionEnd();
   if(reportedEnd>=0&&around.getOffset()>=0&&reportedEnd!=around.getOffset()+end)return false;
  }else{
   CharSequence selected=c.getSelectedText(0);
   if(selected!=null&&selected.length()!=0)return false;
   text=c.getTextBeforeCursor(n+1,InputConnection.GET_TEXT_WITH_STYLES);
   if(text==null)return false;
   end=text.length();
  }
  int p=end-n;
  if(p<0||end>text.length()||!shown.contentEquals(text.subSequence(p,end)))return false;
  // Inspect the untrimmed snapshot so a span extending past the cursor cannot look valid.
  if(text instanceof Spannable){
   Spannable s=(Spannable)text;
   int a=BaseInputConnection.getComposingSpanStart(s);
   if(a>=0)return a==p&&BaseInputConnection.getComposingSpanEnd(s)==end;
  }
  if(text instanceof Spanned){
   Spanned s=(Spanned)text;
   int first=Integer.MAX_VALUE,last=-1;
   for(Object span:s.getSpans(0,text.length(),Object.class)){
    if((s.getSpanFlags(span)&Spanned.SPAN_COMPOSING)==0)continue;
    first=Math.min(first,s.getSpanStart(span));
    last=Math.max(last,s.getSpanEnd(span));
   }
   if(last>=0)return first==p&&last==end;
  }
  // Remote editors may expose the composition only through onUpdateSelection.
  return reportedEnd>=n;
 }
 void cancel(InputConnection current){
  InputConnection c=owner;
  if(c==null||c!=current||shown.isEmpty()){forget();return;}
  boolean batch=false;
  try{
   batch=c.beginBatchEdit();
   if(verified(c)&&owner==c&&Local.ic()==c){
    // Replace only the active composition. Never delete neighboring characters.
    c.commitText("",1);
   }
  }catch(RuntimeException disconnected){
   // The editor can disappear before the keyboard gets a finish callback.
  }finally{
   finish();
   if(batch)try{c.endBatchEdit();}catch(RuntimeException disconnected){}
  }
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
