package tw.nine;
import java.util.*;
import java.io.*;
import tw.nine.ZhuyinEngine.Choice;
public class FourteenTest {
 static void check(boolean b, String why){if(!b) throw new AssertionError(why);}
 static ZhuyinEngine engine()throws IOException{
  return new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
 }
 static Choice find(List<Choice> choices,String word){
  for(Choice c:choices) if(c.word().equals(word))return c;
  return null;
 }
 public static void main(String[] args)throws Exception{
  final String code="191917",word="棒棒的";
  ZhuyinEngine e=engine();
  PhraseDraft d=new PhraseDraft();
  check(Preedit.display(code,e.suggest(code)).equals("ㄉㄥ_ㄉㄥ_ㄉㄜ"),"initial preview");
  String tail=code;
  Choice[] picked=new Choice[3];
  for(int i=0;i<3;i++){
   String w=word.substring(i,i+1);
   List<Choice> bar=e.suggest(tail),list=e.expandedForPick(tail,bar);
   check(find(bar,w)!=null,"bar "+w);
   if(i==0)check(find(list,"謗")!=null,"extended prefix list");
   Choice c=picked[i]=find(list,w);
   check(c!=null && c.consumed()==2,"selection "+w);
   tail=tail.substring(c.consumed());
   d.add(c,!tail.isEmpty(),true,true,1000+i,e);
   check((d.offer==null)==!tail.isEmpty(),"prompt timing "+i);
  }
  PersonalDictionary.Entry entry=d.offer;
  check(entry.word().equals(word)&&entry.reading().equals("ㄅㄤ4 ㄅㄤ4 ㄉㄜ5"),"actual reading "+entry.reading());
  check(!d.expired(2000)&&d.expired(17000),"expiration");
  d.clear();
  check(d.offer==null&&find(e.suggest(code),word)==null,"dismiss without saving");
  for(int i=0;i<3;i++)d.add(picked[i],false,true,true,3000+i,e);
  check(entry.equals(d.offer),"single selections");
  d.clear();
  for(int i=0;i<3;i++)d.add(picked[i],i<2,i<2,true,3000+i,e);
  check(entry.equals(d.offer),"space finishes final choice");
  d.clear();
  d.add(picked[0],false,true,true,50,e);
  d.add(picked[1],false,true,true,15500,e);
  check(d.offer==null,"stale singleton");
  d.add(picked[2],false,true,false,15600,e);
  check(d.offer==null&&d.parts==0,"disallowed field");
  d.add(picked[0],true,false,true,16000,e);
  check(d.parts==0,"automatic flush");
  StringWriter saved=new StringWriter();
  PersonalDictionary.write(saved,Collections.singletonList(entry));
  List<PersonalDictionary.Entry> reloaded=PersonalDictionary.read(new ByteArrayInputStream(saved.toString().getBytes("UTF-8")));
  check(reloaded.size()==1&&entry.equals(reloaded.get(0)),"round trip");
  ZhuyinEngine fresh=engine();
  fresh.setPersonalEntries(reloaded);
  Learning l=new Learning(null);
  for(int j=0;j<5;j++)l.remember(code,"等等的");
  Choice top=l.rank(fresh,code,fresh.suggest(code)).get(0);
  check(top.word().equals(word)&&top.consumed()==6,"custom phrase first "+top.word());
  check(fresh.suggest("ㄅㄤˋㄅㄤˋㄉㄜ˙").get(0).word().equals(word),"explicit tones");
  check(find(fresh.suggest("ㄉㄥ|1917"),word)==null,"locked reading respected");
  for(int i=0;i<3;i++)d.add(picked[i],i<2,true,true,17000+i,fresh);
  check(d.offer==null,"no duplicate prompt");
  System.out.println("14 OK: ㄉㄥ_ㄉㄥ_ㄉㄜ -> 棒 + 棒 + 的 -> "+entry.word()+" ➕ -> TSV -> "+top.word()+" first after reload. Filters, explicit choice, expiry, dismiss, duplicates and history OK");
 }
}
