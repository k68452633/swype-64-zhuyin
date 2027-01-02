package tw.nine;
import android.view.inputmethod.InputConnection;
import android.text.InputType;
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
 void adopt(InputConnection c,String text){owner=c;shown=text;}
 void forget(){owner=null;shown="";}
 void finish(){
  InputConnection c=owner;forget();
  if(c!=null)c.finishComposingText();
 }
 void show(InputConnection c,String text){
  if(c==null||owner!=c)forget();
  if(c==null||text.equals(shown))return;
  if(text.isEmpty()){
   if(owner!=null){forget();c.commitText("",1);c.finishComposingText();}
   return;
  }
  if(c.setComposingText(text,1)){owner=c;shown=text;}
 }
 boolean replace(InputConnection c,String text){
  if(c==null)return false;
  if(owner!=null&&owner!=c){forget();return false;}
  if(!c.commitText(text,1))return false;
  forget();return true;
 }
 boolean moved(int from,int to,int start,int end){
  return owner!=null&&start>=0&&end-start==shown.length()&&(from!=end||to!=end);
 }
}
