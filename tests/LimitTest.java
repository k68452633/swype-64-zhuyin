package tw.nine;
import java.io.*;
// V25: composing-length limit. 35 / 36 / 37 tokens, tone at the tail, backspace, partial choose.
public class LimitTest {
 static void check(boolean yes,String what){if(!yes)throw new AssertionError(what+" input="+Local.input+" len="+Local.input.length());}
 static void type(String s){for(char c:s.toCharArray())Local.append(""+c);}
 public static void main(String[] args)throws Exception{
  Local.engine=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  int max=ZhuyinEngine.MAX_INPUT;check(max==36,"limit");
  String key="861540610318";
  // Below the warning threshold no capacity tag.
  Local.finish();type(key+key);
  check(Local.input.length()==24&&!Local.nearLimit(),"24 tokens no warning");
  // 30 tokens = 6 left: warning starts.
  type("861540");check(Local.remaining()==6&&Local.nearLimit()&&!Local.atLimit(),"warning at 6 left");
  // 35 tokens.
  type("61031");check(Local.input.length()==35&&Local.remaining()==1,"35 tokens");
  int before=Local.fullNotices;
  // 36 tokens: accepted, now full, no notice yet.
  type("8");check(Local.input.length()==36&&Local.atLimit()&&Local.fullNotices==before,"36 tokens accepted silently");
  String full=Local.input;
  // 37th key: ignored, composition kept, user notified.
  Local.append("7");check(Local.input.equals(full)&&Local.fullNotices==before+1,"37th key ignored with notice");
  check(!Local.choices.isEmpty(),"candidates kept when full");
  // Tone at the tail would need a 37th token: refused with notice.
  Local.setTone('ˋ');check(Local.input.equals(full)&&Local.fullNotices==before+2,"tail tone refused with notice");
  // Backspace frees one slot, next key goes in immediately.
  Local.delete();check(Local.input.length()==35&&!Local.atLimit(),"backspace frees one");
  Local.append("7");check(Local.input.length()==36&&Local.input.endsWith("7"),"retype after backspace");
  // Choosing the first part frees space and typing continues.
  ZhuyinEngine.Choice first=null;
  for(ZhuyinEngine.Choice c:Local.choices)if(c.consumed<Local.input.length()){first=c;break;}
  if(first==null)first=Local.choices.get(0);
  // Same state change as Local.accept() after the editor commits the word (no editor in JVM).
  int n=first.consumed;Local.input=Local.input.substring(n);Local.update();
  check(Local.input.length()==36-n&&Local.remaining()==n,"partial choose frees space");
  Local.append("2");check(Local.input.endsWith("2"),"typing continues after choose");
  // Fresh short input never warns.
  Local.finish();type("86154");check(!Local.nearLimit()&&Local.remaining()==31,"short input");
  Local.finish();check(!Local.nearLimit(),"empty input");
  System.out.println("V25 limit: warn at 6 left / 35 / 36 / 37 ignored+notice / tail tone / backspace / partial choose OK");
 }
}
