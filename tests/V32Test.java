package tw.nine;
import java.io.*;
import java.util.*;
public class V32Test {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args)throws Exception{
  PersonalDictionary.Entry phrase=PersonalDictionary.entry("美股","ㄇㄟˇ ㄍㄨˇ");
  check(DictionaryActivity.matches(phrase,"美"),"word search");
  check(DictionaryActivity.matches(phrase,"ㄇㄟ ㄍㄨ"),"reading search");
  check(!DictionaryActivity.matches(phrase,"台灣"),"negative search");
  check(ClipboardPanel.matches("Email @GMAIL.COM","gmail"),"clipboard case");
  check(!ClipboardPanel.matches("中文","英文"),"clipboard negative");
  AutoPhrases a=new AutoPhrases(null);
  a.learn(Collections.singletonList(phrase));
  check(a.active().isEmpty(),"threshold");
  AutoPhrases.Change change=a.learn(Collections.singletonList(phrase));
  check(a.active().contains(phrase),"frequency");
  change.revert();check(a.active().isEmpty(),"undo");
  a.learn(Collections.singletonList(phrase));
  check(AutoPhrases.valid(a.snapshot()),"valid records");
  AutoPhrases loaded=new AutoPhrases(null);check(loaded.restore(a.snapshot())&&loaded.active().contains(phrase),"previous two-use records active immediately");
  FullBackup.Data old=CapacityTest.sample(new HistoryFile.Data(new Learning(null)));
  FullBackup.Data data=new FullBackup.Data(old.words,old.history,old.learning,old.ints,old.flags,old.cursor,old.marks,old.phrases,old.aliases,old.clips,new int[]{30,18,20,120},false,a.snapshot());
  FullBackup.Data result=CapacityTest.roundtrip(data);
  check(Arrays.equals(result.fonts,data.fonts)&&!result.autoEnabled&&result.auto.entries.equals(a.snapshot().entries),"new backup fields");
  check(CapacityTest.roundtrip(old).auto==null,"legacy backup");
  ZhuyinEngine engine=new ZhuyinEngine(new StringReader("美\t100\tㄇㄟ3\n股\t100\tㄍㄨ3\n"));
  engine.setAutoEntries(a.active());
  check(engine.suggest(QualityTest.keysOf(ZhuyinEngine.displayReading(phrase.reading()))).stream().anyMatch(c->c.word().equals(phrase.word())),"auto candidate");
  check(a.forget(phrase)&&a.active().isEmpty(),"forget");
  System.out.println("V32.0 search, two-use learning, undo, forget, backup v3 and legacy compatibility OK");
 }
}
