package tw.nine;
import java.io.*;
import java.util.*;
import tw.nine.ZhuyinEngine.Choice;
public class RankingTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static int at(ZhuyinEngine e,Learning l,String code,String word){
  List<Choice> result=l.rank(e,code,e.suggest(code));
  for(int i=0;i<result.size();i++)if(result.get(i).word().equals(word))return i+1;
  return -1;
 }
 public static void main(String[] args)throws Exception{
  ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  Learning l=new Learning(null);
  for(char tone:ZhuyinEngine.TONES.toCharArray()){
   check(l.bucket("153").equals(l.bucket("ㄉㄨㄢ"+tone)));
   check(l.bucket("153").equals(l.bucket("153"+tone)));
  }
  check(l.bucket("153").equals(l.bucket("ㄉㄨㄢ|")));
  check(l.bucket("19").equals(l.bucket("ㄅㄤˋ"))&&l.bucket("19").equals(l.bucket("ㄉㄥˉ")));
  check(!l.bucket("153").equals(l.bucket("159")));
  int before=at(e,l,"153","短");
  l.remember("ㄉㄨㄢˇ","短");int once=at(e,l,"153","短");
  l.remember("ㄉㄨㄢˇ","短");int twice=at(e,l,"153","短");
  check(before==4&&once==2&&twice==1&&l.scores.size()==1);
  check(at(e,l,"ㄉㄨㄢˋ","短")==-1&&at(e,l,"153ˋ","短")==-1);
  check(at(e,l,"ㄉㄨㄢˋ","段")==1&&at(e,l,"ㄉㄨㄢˉ","端")==1);
  l.remember("153","短");check(l.scores.size()==1);
  System.out.println("153 / 短 rank on fresh history: "+before+" -> "+once+" -> "+twice+" after choosing ㄉㄨㄢˇ twice. ㄉㄨㄢˋ excludes 短. All five tones share a key, and different digit sequences are separate.");
 }
}
