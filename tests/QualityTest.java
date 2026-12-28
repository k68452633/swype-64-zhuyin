package tw.nine;
import java.io.*;
import java.util.*;
import tw.nine.ZhuyinEngine.Choice;

/** V26: handoff edge cases, independent 4-7 char holdout set, and Theme palette checks. */
public class QualityTest {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 static String keysOf(String zhuyin){
  StringBuilder sb=new StringBuilder();
  for(int i=0;i<zhuyin.length();i++){char d=ZhuyinEngine.digitOf(zhuyin.charAt(i));if(d!=0)sb.append(d);}
  return sb.toString();
 }
 static int rankOf(List<Choice> list,String target){
  for(int i=0;i<list.size();i++)if(list.get(i).word.equals(target))return i+1;
  return -1;
 }
 public static void main(String[] args)throws Exception{
  ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  e.setPhraseModel(new PhraseModel(new FileInputStream("app/src/main/assets/phrases23.bin")));

  // 1. Handoff V24 edge cases
  List<Choice> c1=e.suggest("7231871");
  check(rankOf(c1,"你知道嗎")==1,"你知道嗎 should be #1, got "+(c1.isEmpty()?"":c1.get(0).word));

  List<Choice> c2=e.suggest("8815406");
  check(rankOf(c2,"好多人")>=1&&rankOf(c2,"好多人")<=2,"好多人 should be top 2");

  List<Choice> c3=e.suggest("3226");
  check(rankOf(c3,"資金")==1,"資金 stays selectable at #1");
  check(rankOf(c3,"再一次")>=1&&rankOf(c3,"再一次")<=4,"再一次 should surface in top 4, got "+rankOf(c3,"再一次"));

  // 2. Unseen 4-7 char everyday holdout set (never used to tune weights)
  String[][] holdout={
   {"我先回家了","ㄨㄛˇ ㄒㄧㄢ ㄏㄨㄟˊ ㄐㄧㄚ ㄌㄜ˙"},
   {"等等吃什麼","ㄉㄥˇ ㄉㄥˇ ㄔ ㄕㄜˊ ㄇㄜ˙"},
   {"我馬上過去","ㄨㄛˇ ㄇㄚˇ ㄕㄤˋ ㄍㄨㄛˋ ㄑㄩˋ"},
   {"今天好累喔","ㄐㄧㄣ ㄊㄧㄢ ㄏㄠˇ ㄌㄟˋ ㄛ˙"},
   {"下班一起吃","ㄒㄧㄚˋ ㄅㄢ ㄧˋ ㄑㄧˇ ㄔ"},
   {"可以幫我嗎","ㄎㄜˇ ㄧˇ ㄅㄤ ㄨㄛˇ ㄇㄚ˙"},
   {"你現在在哪","ㄋㄧˇ ㄒㄧㄢˋ ㄗㄞˋ ㄗㄞˋ ㄋㄚˇ"},
   {"我等一下到","ㄨㄛˇ ㄉㄥˇ ㄧˊ ㄒㄧㄚˋ ㄉㄠˋ"},
   {"這個多少錢","ㄓㄜˋ ㄍㄜ˙ ㄉㄨㄛ ㄕㄠˇ ㄑㄧㄢˊ"},
   {"不好意思喔","ㄅㄨˋ ㄏㄠˇ ㄧˋ ㄙ ㄛ˙"},
   {"真的假的啦","ㄓㄣ ㄉㄜ˙ ㄐㄧㄚˇ ㄉㄜ˙ ㄌㄚ˙"},
   {"先這樣好了","ㄒㄧㄢ ㄓㄜˋ ㄧㄤˋ ㄏㄠˇ ㄌㄜ˙"},
   {"我再看一下","ㄨㄛˇ ㄗㄞˋ ㄎㄢˋ ㄧˊ ㄒㄧㄚˋ"},
   {"明天要上班","ㄇㄧㄥˊ ㄊㄧㄢ ㄧㄠˋ ㄕㄤˋ ㄅㄢ"},
   {"周末去哪裡","ㄓㄡ ㄇㄛˋ ㄑㄩˋ ㄋㄚˇ ㄌㄧˇ"},
   {"你吃飽了嗎","ㄋㄧˇ ㄔ ㄅㄠˇ ㄌㄜ˙ ㄇㄚ˙"},
   {"最近還好嗎","ㄗㄨㄟˋ ㄐㄧㄣˋ ㄏㄞˊ ㄏㄠˇ ㄇㄚ˙"},
   {"晚點再聯絡","ㄨㄢˇ ㄉㄧㄢˇ ㄗㄞˋ ㄌㄧㄢˊ ㄌㄨㄛˋ"},
   {"我忘記帶了","ㄨㄛˇ ㄨㄤˋ ㄐㄧˋ ㄉㄞˋ ㄌㄜ˙"},
   {"手機沒電了","ㄕㄡˇ ㄐㄧ ㄇㄟˊ ㄉㄧㄢˋ ㄌㄜ˙"},
   {"請稍等一下","ㄑㄧㄥˇ ㄕㄠ ㄉㄥˇ ㄧˊ ㄒㄧㄚˋ"},
   {"沒什麼問題","ㄇㄟˊ ㄕㄜˊ ㄇㄜ˙ ㄨㄣˋ ㄊㄧˊ"},
   {"這樣可以嗎","ㄓㄜˋ ㄧㄤˋ ㄎㄜˇ ㄧˇ ㄇㄚ˙"},
   {"我不太確定","ㄨㄛˇ ㄅㄨˊ ㄊㄞˋ ㄑㄩㄝˋ ㄉㄧㄥˋ"},
   {"應該來得及","ㄧㄥ ㄍㄞ ㄌㄞˊ ㄉㄜ˙ ㄐㄧˊ"},
   {"外面在下雨","ㄨㄞˋ ㄇㄧㄢˋ ㄗㄞˋ ㄒㄧㄚˋ ㄩˇ"},
   {"記得帶雨傘","ㄐㄧˋ ㄉㄜ˙ ㄉㄞˋ ㄩˇ ㄙㄢˇ"},
   {"辛苦你了喔","ㄒㄧㄣ ㄎㄨˇ ㄋㄧˇ ㄌㄜ˙ ㄛ˙"},
   {"祝你生日快樂","ㄓㄨˋ ㄋㄧˇ ㄕㄥ ㄖˋ ㄎㄨㄞˋ ㄌㄜˋ"},
   {"先去洗澡了","ㄒㄧㄢ ㄑㄩˋ ㄒㄧˇ ㄗㄠˇ ㄌㄜ˙"}
  };
  int top1=0,top3=0;
  for(String[] pair:holdout){
   int r=rankOf(e.suggest(keysOf(pair[1])),pair[0]);
   if(r==1)top1++;
   if(r>=1&&r<=3)top3++;
  }
  check(top1>=13&&top3>=17,"holdout regression: top1="+top1+" top3="+top3);

  // 3. Theme palette sanity checks (Light stays V24/V25 exact; Dark uses dark surfaces & bright ink)
  int saved=Pulse.theme;
  try{
   Pulse.theme=Theme.LIGHT;
   check(!Theme.dark(null)&&Theme.barBg(null)==0xffeaeaea&&Theme.keyInk(null)==0xff424242&&Theme.iconTint(null)==0,"light theme exact");
   Pulse.theme=Theme.DARK;
   check(Theme.dark(null)&&Theme.barBg(null)!=0xffeaeaea&&Theme.keyInk(null)!=0xff424242&&Theme.iconTint(null)!=0,"dark theme active");
   Pulse.theme=Theme.SYSTEM;
   check(!Theme.dark(null),"system theme null-safe fallback");
  }finally{Pulse.theme=saved;}

  System.out.println("V26 quality: 你知道嗎 #1 / 好多人 #"+rankOf(c2,"好多人")+" / 再一次 #"+rankOf(c3,"再一次")+" (資金 #1) / holdout top1="+top1+"/"+holdout.length+" top3="+top3+"/"+holdout.length+" / Theme light+dark+system OK");
 }
}
