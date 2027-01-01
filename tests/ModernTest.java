package tw.nine;
import java.util.*;
import java.io.*;
import java.util.List;
import tw.nine.ZhuyinEngine.Choice;
public class ModernTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void invalid(byte[] file)throws Exception{
  try{HistoryFile.read(new ByteArrayInputStream(file));throw new AssertionError("accepted invalid backup");}
  catch(IOException expected){}
 }
 static byte[] encode(HistoryFile.Data d)throws Exception{
  ByteArrayOutputStream b=new ByteArrayOutputStream();HistoryFile.write(b,d);return b.toByteArray();
 }
 static void run()throws Exception{
  Learning l=new Learning(null);
  ZhuyinEngine e=new ZhuyinEngine(new FileReader("app/src/main/assets/lexicon.tsv"));
  NextWords model=new NextWords(new FileReader("app/src/main/assets/next16.tsv"));
  List<Choice> base=e.suggest("03");
  List<Choice> ranked=Learning.contextual(e,"03",base,l,"吃",model.suggest("吃"));
  System.out.println("03 default "+base.get(0).word+" / after 吃 "+ranked.get(0).word);
  check(ranked.get(0).word.equals("飯"));check(!base.get(0).word.equals("飯"));
  check(Learning.contextual(e,"03",base,l,"",model.suggest("吃"))==base);
  for(Choice c:Learning.contextual(e,"03ˇ",e.suggest("03ˇ"),l,"吃",model.suggest("吃")))check(!c.word.equals("飯"));
  List<Choice> plain=e.suggest("153");
  l.learn("153","短","太");Learning.Change delta=l.learn("153","短","太");
  for(int i=0;i<4;i++)l.learn("153","段","一");
  List<Choice> preferred=l.rank(e,"153",plain);
  check(preferred.get(0).word.equals("段"));
  check(Learning.contextual(e,"153",preferred,l,"太",Collections.emptyList()).get(0).word.equals("短"));
  check(Learning.contextual(e,"153",preferred,l,"一",Collections.emptyList()).get(0).word.equals("段"));
  delta.revert();check(l.sequence==6);
  byte[] original=encode(new HistoryFile.Data(l));
  Learning.Change mistake=l.learn("153","短","一");
  check(l.sequence==7);mistake.revert();check(Arrays.equals(original,encode(new HistoryFile.Data(l))));
  HistoryFile.Data data=HistoryFile.read(new ByteArrayInputStream(original));
  l.clear();l.enable(false);l.restore(data);
  check(!l.enabled&&l.scores.size()==4&&l.sequence==6);l.enable(true);
  check(l.rank(e,"153",plain).get(0).word.equals("段"));
  check(Learning.contextual(e,"153",plain,l,"太",Collections.emptyList()).get(0).word.equals("短"));
  check(!new String(original,"UTF-8").contains("短"));
  for(int i=0;i<original.length;i++){byte[] corrupt=original.clone();corrupt[i]^=8;invalid(corrupt);}
  invalid(Arrays.copyOf(original,original.length-2));invalid(new byte[HistoryFile.MAX_BYTES+1]);
  invalid(encode(new HistoryFile.Data(1,Collections.singletonMap("bad",1L))));
  invalid(encode(new HistoryFile.Data(1,Collections.singletonMap(data.entries.keySet().iterator().next(),1L))));
  for(int i=0;i<Learning.CAP/2+76;i++)l.learn("153","例"+i,"前");
  byte[] full=encode(new HistoryFile.Data(l));
  check(HistoryFile.read(new ByteArrayInputStream(full)).entries.size()==Learning.CAP);
  l.learn("17","的","我").revert();check(Arrays.equals(full,encode(new HistoryFile.Data(l))));
  System.out.println("21 OK: context-specific ranking, tone filtering, learning rollback at capacity, backup restore, malformed, oversized and single-byte changes.");
 }
 public static void main(String[] args)throws Exception{run();}
}
