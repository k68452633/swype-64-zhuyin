package tw.nine;
import java.io.*;
import java.lang.reflect.*;
import java.util.concurrent.*;
import android.os.Handler;
import android.inputmethodservice.InputMethodService;
import static tw.nine.SixteenTest.*;
public class CheckSuggestions {
 static void put(String name,Object obj)throws Exception{
  Field f=Suggestions.class.getDeclaredField(name);f.setAccessible(true);f.set(null,obj);
 }
 static void drain(Handler loop)throws Exception{
  Field f=Suggestions.class.getDeclaredField("worker");f.setAccessible(true);
  ((ExecutorService)f.get(null)).submit(()->{}).get(5,TimeUnit.SECONDS);
  while(!loop.tasks.isEmpty())loop.tasks.remove().run();
 }
 static void run() throws Exception {
  InputMethodService ime=Bar.ime=new InputMethodService();
  Editor box=new Editor();ime.link=box.ic;
  Local.enabled=true;
  Handler loop=new Handler();put("main",loop);
  put("chinese",new NextWords(new FileReader("app/src/main/assets/next16.tsv")));
  put("english",new Spell(new FileReader("app/src/main/assets/english16.tsv")));
  box.text="早上";Suggestions.accepted("早上",false);
  ok(!Suggestions.predicting()&&Suggestions.items().isEmpty(),"prediction defaults off");
  ok(Suggestions.prior().equals("早上"),"context remains active");
  Pulse.nextPrediction=true;Suggestions.clear(false);
  Suggestions.accepted("早上",false);
  ok(Suggestions.predicting(),"predict");
  int old=Suggestions.version();
  Suggestions.selection(2,2,-1,-1);
  Suggestions.pick(old,"起床");Suggestions.pick(old,"起床");
  ok(box.text.equals("早上起床")&&Suggestions.predicting(),"tap once");
  Suggestions.pick(Suggestions.version(),"了");
  ok(box.text.equals("早上起床了"),"chain");
  Suggestions.selection(5,5,-1,-1);Suggestions.selection(3,3,-1,-1);
  ok(!Suggestions.predicting(),"move cancel");
  box.text="今天";Suggestions.accepted("今天",false);
  box.text="改變";Suggestions.pick(Suggestions.version(),"下午");
  ok(box.text.equals("改變"),"stale context");
  box.text="早上";Suggestions.accepted("早上",false);
  int stalePrediction=Suggestions.version();
  Pulse.nextPrediction=false;
  ok(!Suggestions.predicting()&&Suggestions.items().isEmpty(),"prediction disabled");
  Suggestions.pick(stalePrediction,"起床");ok(box.text.equals("早上"),"disabled tap ignored");
  Suggestions.clear(false);
  Local.mode=PanelMode.ENGLISH;
  box.text="On ";
  for(char c:"satarday".toCharArray())Suggestions.letter(""+c);
  drain(loop);
  ok(Suggestions.items().get(1).word().equals("Saturday"),"English async");
  old=Suggestions.version();Suggestions.pick(old,"Saturday");Suggestions.pick(old,"Saturday");
  ok(box.text.equals("On Saturday")&&box.composition.isEmpty(),"correction");
  Local.commit(" ");
  for(char c:"teh".toCharArray())Suggestions.letter(""+c);
  Local.commit(" ");drain(loop);
  ok(box.text.equals("On Saturday teh ")&&Suggestions.items().isEmpty(),"space ignores pending correction");
  for(char c:"helo".toCharArray())Suggestions.letter(""+c);
  Suggestions.erase();drain(loop);
  ok(box.composition.equals("hel")&&Suggestions.items().get(0).word().equals("hel"),"backspace");
  Suggestions.selection(0,0,0,3);ok(Suggestions.items().isEmpty(),"move cancels suggestions");
  Suggestions.letter("z");Suggestions.selection(1,1,-1,-1);drain(loop);
  ok(Suggestions.items().isEmpty()&&box.text.endsWith("helz"),"editor ended composition");
  ime.editor.inputType=0x81;Suggestions.letter("x");drain(loop);
  ok(box.text.endsWith("helzx")&&Suggestions.items().isEmpty(),"password");
  Pulse.nextPrediction=true;Local.mode=PanelMode.ZHUYIN;Suggestions.accepted("早上",false);
  ok(!Suggestions.predicting(),"no password predictions");
  System.out.println("Integrated: Chinese chained taps, stale events, English worker result order, correction, space, backspace, cursor change and password OK");
 }
 public static void main(String[] args){
  try{run();System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}
 }
}
