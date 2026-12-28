package tw.nine;
import java.util.*;
import java.io.*;
import tw.nine.ZhuyinEngine.Choice;
public class PhraseTest{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void top(ZhuyinEngine engine,String keys,String word){
  List<Choice> list=engine.suggest(keys);
  check(!list.isEmpty()&&list.get(0).word.equals(word)&&list.get(0).consumed==keys.length(),keys+" wanted "+word);
 }
 public static void main(String[] args)throws Exception{
  ZhuyinEngine e=new ZhuyinEngine(new FileReader("app/src/main/assets/lexicon.tsv"));
  e.setPhraseModel(new PhraseModel(new FileInputStream("app/src/main/assets/phrases23.bin")));
  top(e,"86154","很多");
  top(e,"8615406","很多人");
  top(e,"86ˇ154ˉ06ˊ","很多人");
  top(e,"ㄏㄣ~ㄉㄨㄛ~ㄖㄣ|","很多人");
  top(e,"ㄩ~ㄔㄚ~ㄨㄛ~ㄖㄣˋ","魚叉我認");
  top(e,"861540610318","很多人都知道");
  top(e,"861549223","很多時間");top(e,"861544920","很多朋友");
  top(e,"861549529","很多事情");top(e,"208615406","有很多人");
  top(e,"1122188","大家好");top(e,"5482853","我喜歡");top(e,"967729","什麼意思");
  for(Choice c:e.suggest("8615406ˋ"))check(!c.word.equals("很多人"),"wrong final tone");
  check(Preedit.display("8615406",e.suggest("8615406")).equals("ㄏㄣ_ㄉㄨㄛ_ㄖㄣ"),"phrase preview");
  check(e.suggest("8615406").stream().anyMatch(x->x.word.equals("很多")&&x.consumed==5),"keep partial");
  int baseline=0,wins=0,third=0,count=0;
  List<String> sample=new ArrayList<>();
  try(BufferedReader r=new BufferedReader(new FileReader("tests/phrase-cases.tsv"))){
   String line;while((line=r.readLine())!=null){
    String[] fields=line.split("\t");String target=fields[0],keys=fields[1];
    count++;if(target.equals(fields[2]))baseline++;
    List<Choice> list=e.suggest(keys);
    check(list.size()<=48&&!list.isEmpty(),"length");
    if(list.get(0).word.equals(target))wins++;
    if(list.stream().limit(3).anyMatch(x->x.word.equals(target)))third++;
    Set<String> seen=new HashSet<>();
    for(Choice c:list){
     check(c.consumed>0&&c.consumed<=keys.length(),"consumption");
     check(ZhuyinEngine.matches(keys.substring(0,c.consumed),c.reading,false),"invalid sound "+c.word);
     check(seen.add(c.word+":"+c.consumed),"duplicate");
    }
    for(int i=1;i<=keys.length();i++)sample.add(keys.substring(0,i));
   }
  }
  System.out.println("Selected phrase fixtures: "+count+" V22 first "+baseline+", V23 first "+wins+" / top three "+third);
  check(wins>=105&&third>=110,"fixture regression");
  e.setPersonalEntries(Collections.singletonList(PersonalDictionary.entry("狠多人","ㄏㄣˇ ㄉㄨㄛ ㄖㄣˊ")));
  top(e,"8615406","狠多人");e.setPersonalEntries(Collections.emptyList());top(e,"8615406","很多人");
  for(String s:sample)e.suggest(s);
  long[] elapsed=new long[3*sample.size()];
  for(int i=0;i<elapsed.length;i++){
   String s=sample.get(i%sample.size());long start=System.nanoTime();
   e.suggest(s);elapsed[i]=System.nanoTime()-start;
  }
  Arrays.sort(elapsed);
  System.out.println("Developer JVM, warm decoder only. "+elapsed.length+" key prefixes, median "+elapsed[elapsed.length/2]/1000+" us, p95 "+elapsed[elapsed.length*95/100]/1000+" us.");
  for(int d=0;d<10;d++){
   String s=String.join("",Collections.nCopies(36,""+d));check(e.suggest(s).size()<=48,"long run");
  }
 }
}
