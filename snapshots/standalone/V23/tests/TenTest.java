package tw.nine;
import java.io.*;
import java.util.*;
import tw.nine.ZhuyinEngine.Choice;
public class TenTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static String type(ShiftState s,String keys){
  StringBuilder buf=new StringBuilder();
  for(char key:keys.toCharArray()){
   if(key==' '||key=='.'){s.interrupt();buf.append(key);}
   else {buf.append(s.letter(""+key));s.typed();}
  }
  return buf.toString();
 }
 static void states(){
  ShiftState k=new ShiftState(false);
  check(type(k,"abc").equals("abc"));
  k.tap(10);check(type(k,"abc").equals("Abc"));
  k.tap(90);k.tap(230);check(k.locked());
  check(type(k,"test. abc xyz").equals("TEST. ABC XYZ"));
  k.tap(340);check(!k.upper()&&!k.locked());
  k.tap(500);k.tap(500+ShiftState.DOUBLE_MS+1);check(!k.upper());
  k.tap(1030);k.interrupt();k.tap(1060);check(!k.upper());
  k.tap(1100);k.tap(1100+ShiftState.DOUBLE_MS);check(k.locked());
  check(!new ShiftState(false).locked());
  check(type(new ShiftState(true),"abc").equals("Abc"));
  System.out.println("Shift OK: single, double, continuous, unlock, interrupted, slow, boundary, reset.");
 }
 static List<Choice> expanded(ZhuyinEngine e,String input){
  List<Choice> bar=e.suggest(input),all=e.expanded(input,bar);
  for(Choice c:all)check(!c.reading.isEmpty());
  Set<String> seen=new HashSet<>();
  int index=0;
  for(Choice c:all){
   check(c.consumed>0&&c.consumed<=input.length());
   check(seen.add(c.word+"\t"+c.consumed));
   int i=index++;
   if(i>=0&&i<bar.size()){
    Choice ref=bar.get(i);
    check(ref.word.equals(c.word)&&ref.reading.equals(c.reading)&&ref.consumed==c.consumed);
   }else if(i>=bar.size())check(c.consumed==input.length()&&ZhuyinEngine.matches(input,c.reading,false));
  }
  check(all.size()>=bar.size());
  for(int cols:new int[]{1,3,6,8,14}){
   int[] cuts=CandidatePanel.breaks(all,cols);
   check(cuts[0]==0&&cuts[cuts.length-1]==all.size());
   for(int i=1;i<cuts.length;i++){
    int used=0;
    for(int j=cuts[i-1];j<cuts[i];j++)used+=CandidatePanel.span(all.get(j).word,cols);
    check(used>0&&used<=cols);
   }
  }
  return all;
 }
 public static void main(String[] args)throws Exception{
  states();
  ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  String best="";int count=0;
  for(int i=0;i<110;i++){
   String code=i<10?(""+i):String.format(Locale.ROOT,"%02d",i-10);
   int size=expanded(e,code).size();
   if(size>count){best=code;count=size;}
  }
  check(count>48);
  check(expanded(e,"").isEmpty());
  check(expanded(e,"7288").get(0).word.equals("你好"));
  String input="ㄋㄧˇㄏㄠˇ";
  List<Choice> narrowed=expanded(e,input);
  check(narrowed.stream().anyMatch(c->c.word.equals("你好")&&c.consumed==input.length()));
  check(narrowed.stream().anyMatch(c->c.word.equals("你")&&input.substring(c.consumed).equals("ㄏㄠˇ")));
  for(int i=0;i<5;i++){
   String s="ㄇㄚ"+ZhuyinEngine.TONES.charAt(i);
   List<Choice> a=expanded(e,s);
   check(!a.isEmpty());
   for(Choice c:a)if(c.consumed==s.length())check(c.reading.equals("ㄇㄚ"+(i+1)));
  }
  e.setPersonalEntries(Collections.singletonList(PersonalDictionary.entry("我的測試字","ㄋㄧˇ ㄏㄠˇ")));
  check(expanded(e,"7288").get(0).word.equals("我的測試字"));
  check(CandidatePanel.span("𠮷",6)==1);
  System.out.println("110 codes, 5 widths, original rank, word-only candidates, partial consumption, tones, personal dictionary OK. "+best+": "+e.suggest(best).size()+" -> "+count);
 }
}
