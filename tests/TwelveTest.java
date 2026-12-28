package tw.nine;
import java.io.*;
public class TwelveTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static int simulate(int duration,boolean inside){
  RepeatDelete.Press p=new RepeatDelete.Press();int deletes=0;
  for(int t=RepeatDelete.DELAY;t<=duration;t+=RepeatDelete.INTERVAL)if(p.tick(true))deletes++;
  if(p.release(inside))deletes++;
  check(!p.tick(true)&&!p.release(true));
  return deletes;
 }
 static void repeat()throws Exception{
  check(Tap.group(null,new int[]{8})==Tap.DELETE);
  check(Tap.group("⌫",new int[]{8,10})==Tap.DELETE);
  check(Tap.group("8",new int[]{56})!=Tap.DELETE);
  check(Tap.group(null,new int[]{10})!=Tap.DELETE);
  check(simulate(80,true)==1&&simulate(399,true)==1&&simulate(399,false)==0);
  check(simulate(400,true)==1&&simulate(490,true)==2&&simulate(1000,true)==7);
  check(simulate(490,false)==2);
  RepeatDelete.Press interrupted=new RepeatDelete.Press();
  check(interrupted.tick(true)&&!interrupted.tick(false)&&!interrupted.tick(true)&&!interrupted.release(true));
  RepeatDelete.Press cancelled=new RepeatDelete.Press();
  check(!cancelled.release(false)&&!cancelled.tick(true));
  Local.engine=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  Local.input="7288";Local.update();
  RepeatDelete.Press hold=new RepeatDelete.Press();
  for(String next:new String[]{"728","72","7",""}){
   if(hold.tick(true))Local.delete();
   check(Local.input.equals(next));
  }
  check(!hold.release(true)&&Local.choices.isEmpty()&&Local.readings.isEmpty());
  System.out.println("Backspace: short, hold, cancel, lost editor, no extra release, number 8 and composition OK");
 }
 static void tabs(){
  PanelMode m=PanelMode.ZHUYIN;
  for(int i=0;i<100;i++){
   check("EN".equals(m.languageLabel())&&"123".equals(m.numbersLabel())&&m.canOpenDigits());
   m=m.languageTarget();check(m==PanelMode.ENGLISH&&"注音".equals(m.languageLabel())&&"123".equals(m.numbersLabel()));
   m=m.languageTarget();check(m==PanelMode.ZHUYIN);
   m=PanelMode.DIGITS;check("EN".equals(m.languageLabel())&&"符號".equals(m.numbersLabel())&&!m.canOpenDigits());
   Local.mode=m;
   for(int j=0;j<8;j++){Local.numbers();check(Local.mode==PanelMode.DIGITS);}
   m=m.languageTarget();check(m==PanelMode.ENGLISH&&m.canOpenDigits());
   Local.mode=m;Local.language();check(Local.mode==PanelMode.ZHUYIN);
   m=Local.mode;
  }
  System.out.println("100 language/numeric toolbar cycles, 800 extra taps ignored OK");
 }
 public static void main(String[] args)throws Exception{repeat();tabs();}
}
