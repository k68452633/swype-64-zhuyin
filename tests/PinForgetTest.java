package tw.nine;

import java.io.*;
import java.util.*;
import tw.nine.ZhuyinEngine.Choice;

/** V27: reading-specific pin ("這個讀音優先") and single-entry forget ("忘記這個排序"). */
public class PinForgetTest {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 static String top(ZhuyinEngine e,Learning l,String input){
  List<Choice> ranked=l.rank(e,input,e.suggest(input));
  check(!ranked.isEmpty(),"empty for "+input);
  return ranked.get(0).word();
 }
 public static void main(String[] args)throws Exception{
  ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  Learning l=new Learning(null);

  // Baseline for 153 and 153ˋ
  String base153=top(e,l,"153");
  String base4th=top(e,l,"153ˋ");
  check(!base153.equals("短"),"短 should not be default #1 on 153");

  // 1. Pin reading ㄉㄨㄢ3 -> 短
  l.pinReading("ㄉㄨㄢ3","短");
  check(l.isPinned("ㄉㄨㄢ3","短"),"isPinned true");
  check(!l.isPinned("ㄉㄨㄢ4","短"),"other tone not pinned");
  check(top(e,l,"153").equals("短"),"短 promoted on 153");
  check(top(e,l,"153ˇ").equals("短"),"短 promoted on 153ˇ");
  check(top(e,l,"153ˋ").equals(base4th),"4th tone 153ˋ untouched");
  for(Choice c:l.rank(e,"153ˋ",e.suggest("153ˋ")))check(!c.word().equals("短"),"短 excluded on 153ˋ");

  // Personal dictionary still beats reading pin
  e.setPersonalEntries(Collections.singletonList(PersonalDictionary.entry("自訂短","ㄉㄨㄢˇ")));
  check(top(e,l,"153").equals("自訂短"),"personal dictionary beats pin");
  e.setPersonalEntries(Collections.emptyList());
  check(top(e,l,"153").equals("短"),"pin resumes after personal cleared");

  // Round-trip through .n9learn HistoryFile
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  HistoryFile.write(buf,new HistoryFile.Data(l));
  Learning restored=new Learning(null);
  restored.restore(HistoryFile.read(new ByteArrayInputStream(buf.toByteArray())));
  check(restored.isPinned("ㄉㄨㄢ3","短"),"pin survives .n9learn restore");
  check(top(e,restored,"153").equals("短"),"restored pin ranks #1");

  // Unpin restores default
  check(l.unpinReading("ㄉㄨㄢ3","短"),"unpin returns true");
  check(!l.isPinned("ㄉㄨㄢ3","短"),"isPinned false after unpin");
  check(top(e,l,"153").equals(base153),"default order restored");

  // 2. Forget single learned word (group + context) without touching other entries
  l.learn("153","短","");l.learn("153","短","");
  l.learn("153","端","");l.learn("153","端","");
  l.learn("03","飯","吃");l.learn("03","飯","吃");
  l.learn("7288","你好","");
  check(l.hasLearned("153","短",""),"hasLearned 短");
  check(l.hasLearned("153","端",""),"hasLearned 端");
  check(l.hasLearned("03","飯","吃"),"hasLearned 飯+吃");

  int r1=l.forget("153","短","");
  check(r1==1,"removed 1 entry for 短");
  check(!l.hasLearned("153","短",""),"短 forgotten");
  check(l.hasLearned("153","端",""),"端 preserved");
  check(l.hasLearned("7288","你好",""),"other group preserved");
  check(top(e,l,"153").equals("端"),"端 still ranked #1 after forgetting 短");

  int r2=l.forget("03","飯","吃");
  check(r2==2,"removed both group and context scores for 飯");
  check(!l.hasLearned("03","飯","吃"),"飯+吃 forgotten");
  check(!l.hasLearned("03","飯",""),"飯 group forgotten");
  check(l.forget("03","飯","吃")==0,"second forget is no-op");

  System.out.println("V27 pin+forget: reading pin / 4th tone isolation / personal priority / .n9learn round-trip / unpin / targeted forget OK");
 }
}
