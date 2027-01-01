package tw.nine;
import java.io.*;
import java.util.*;
public class ReadingTest {
 static void check(boolean yes){if(!yes)throw new AssertionError("input "+Local.input+" "+Local.readings);}
 static void type(String s){Local.finish();for(char c:s.toCharArray())Local.append(""+c);}
 static boolean has(String w){return Local.choices.stream().anyMatch(c->c.word.equals(w)&&c.consumed==Local.input.length());}
 static void pick(String s){check(Local.readings.contains(s));Local.chooseReading(s);check(Reading.locked(Local.input).equals(s));}
 public static void main(String[] args)throws Exception{
  Local.engine=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  Local.enabled=true;
  type("29826");pick("ㄧㄥ");
  Local.nextTone();check(Local.input.equals("ㄧㄥˉ826"));
  Local.nextTone();check(Local.input.equals("ㄧㄥˊ826")&&has("迎新"));
  pick("ㄒㄧㄣ");Local.nextTone();check(Local.input.equals("ㄧㄥˊㄒㄧㄣˉ")&&has("迎新"));
  Local.finish();Local.nextTone();check(Local.input.isEmpty());
  type("71");Local.nextTone();check(Local.input.equals("71ˉ"));
  Local.delete();Local.nextTone();check(Local.input.equals("71ˉ"));
  Local.enabled=false;
  type("29826");
  check(Local.readings.containsAll(Arrays.asList("ㄧㄥ","ㄍㄥ","ㄧㄤ","ㄍㄤ")));
  check(has("更新")&&has("迎新"));pick("ㄍㄥ");check(has("更新")&&!has("迎新"));
  Local.unlock();check(Local.input.equals("29826"));pick("ㄧㄥ");check(!has("更新")&&has("迎新"));
  Local.setTone('ˊ');pick("ㄒㄧㄣ");Local.setTone('ˉ');check(has("迎新"));
  type("71");pick("ㄇㄚ");
  String[] words={"媽","麻","馬","罵","嗎"};
  for(int i=0;i<5;i++){
   Local.setTone(ZhuyinEngine.TONES.charAt(i));check(has(words[i]));
   for(ZhuyinEngine.Choice c:Local.choices)check(c.reading.equals("ㄇㄚ"+(i+1)));
  }
  Local.delete();check(Local.input.equals("ㄇㄚ|"));Local.delete();check(Local.input.equals("71"));
  Local.delete();check(ZhuyinEngine.symbolsForSingleKey(Local.input).equals("ㄇㄋㄜㄝ"));Local.delete();check(Local.input.isEmpty()&&Local.readings.isEmpty());
  type("72");pick("ㄋㄧ");Local.append("8");Local.append("8");pick("ㄏㄠ");check(has("你好"));
  Local.setTone('ˇ');check(has("你好"));Local.unlock();check(has("你好"));
  type("72");pick("ㄋㄧ");Local.setTone('ˇ');Local.append("8");Local.append("8");pick("ㄏㄠ");Local.setTone('ˇ');check(has("你好"));
  check(Local.choices.stream().anyMatch(c->c.word.equals("你")&&Local.input.substring(c.consumed).equals("ㄏㄠˇ")));
  type("72ˇ88ˇ");check(has("你好"));
  Local.engine.setPersonalEntries(Collections.singletonList(PersonalDictionary.entry("個人詞","ㄍㄥ ㄒㄧㄣ")));
  type("29826");pick("ㄍㄥ");check(Local.choices.get(0).word.equals("個人詞"));
  type("22");pick("ㄐㄧ");check(Local.toneOptions.equals("ˉˊˇˋ"));
  Local.setTone('ˋ');Local.setTone('˙');check(Local.input.equals("ㄐㄧˋ"));
  Local.enabled=true;Local.nextTone();check(Local.input.equals("ㄐㄧˉ"));
  Local.input="ㄇㄚˉㄐㄧ|";Local.update();check(!Local.toneOptions.contains("˙"));
  Local.engine.setPersonalEntries(Collections.singletonList(PersonalDictionary.entry("吉","ㄐㄧ˙")));
  type("22");pick("ㄐㄧ");check(Local.toneOptions.contains("˙"));
  Local.setTone('˙');check(has("吉"));Local.engine.setPersonalEntries(Collections.emptyList());
  Local.finish();check(Local.readings.isEmpty()&&Local.input.isEmpty());
  System.out.println("Reading filter / all five tones / reselect / backspace / multi-syllable / personal dictionary OK");
  Set<String> syllables=new HashSet<>();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"))){
   String line;while((line=r.readLine())!=null){
    String reading=line.split("\t")[2];if(!reading.contains(" "))syllables.add(reading);
   }
  }
  for(String reading:syllables){
   String syllable=reading.substring(0,reading.length()-1);
   String digits="";for(char c:syllable.toCharArray())digits+=ZhuyinEngine.digitOf(c);
   Local.input=digits;Local.update();pick(syllable);Local.setTone(ZhuyinEngine.TONES.charAt(reading.charAt(reading.length()-1)-'1'));
   check(!Local.choices.isEmpty());
   for(ZhuyinEngine.Choice c:Local.choices)check(c.reading.equals(reading));
   Local.unlock();check(Local.input.equals(digits));
  }
  System.out.println(syllables.size()+" distinct single-syllable readings in packaged lexicon OK");
 }
}
