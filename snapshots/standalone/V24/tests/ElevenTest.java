package tw.nine;
import java.util.*;
import java.io.*;
import java.lang.reflect.Proxy;
import android.content.SharedPreferences;
import tw.nine.ZhuyinEngine.Choice;
public class ElevenTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void gestures(){
  Swipe s=new Swipe();
  s.begin(90,100);check(s.delta(99,108)==0&&!s.drift&&!s.moving);
  check(s.delta(113,105)==0&&s.drift&&!s.moving);
  check(s.delta(114,106)==1&&s.moving);
  check(s.delta(130,107)==1&&s.delta(130,108)==0&&s.delta(98,101)==-2);
  s.begin(130,100);check(s.delta(58,100)==-4);
  s.begin(130,100);check(s.delta(124,64)==0&&s.delta(41,55)==0&&!s.moving);
  s.begin(30,0);check(s.delta(90,0)==3);check(s.delta(90,0)==0);
  Set<Character> seen=new HashSet<>();
  for(int i=0;i<10;i++){
   String symbols=ZhuyinEngine.GROUPS[i];
   check(Tap.group("\ufeff"+symbols,null)==i);
   check(Tap.group(null,new int[]{48+i,symbols.charAt(0)})==i);
   check(Tap.group(""+i,new int[]{48+i})==-1);
   for(int w:new int[]{160,320,411,720})for(int x:new int[]{1,w/2,w-2}){
    PhoneticStrip p=new PhoneticStrip(symbols,x,180,w,44,58,34);
    check(p.left>=0&&p.left+p.cell*symbols.length()<=w);
    check(p.at(x,180)>=0&&p.at(x,260)==-1);
    for(int j=0;j<symbols.length();j++){
     int a=p.left+j*p.cell+p.cell/2;
     check(p.at(a,180)==j&&p.at(a,120)==j);
     check(Reading.literal(symbols.charAt(j)));seen.add(symbols.charAt(j));
    }
   }
  }
  check(seen.size()==37);
  for(int i=0;i<2;i++){
   for(int j=0;j<3;j++)check(Symbols.PAGES[i][j].length()==10-j-(j==2?1:0));
  }
  check(String.join("",Symbols.PAGES[0]).equals("1234567890@$&_():;\"☺!#=/+?"));
  check(String.join("",Symbols.PAGES[1]).equals("·™€`^¥«»{}©®|°[]<>£¢¡%*\\~¿"));
  check(Arrays.stream(Symbols.WIDTHS).sum()==200&&Symbols.WIDTHS[0]==Symbols.WIDTHS[1]);
  check(String.join("",Symbols.BOTTOM).equals("swypeABC,- '.enter"));
  System.out.println("37 glyphs, 120 strip geometries, edge release, cancel, both symbol pages and bidirectional cursor gestures OK.");
 }
 static final Map<String,Object> disk=new HashMap<>();
 static SharedPreferences mock(){
  return (SharedPreferences)Proxy.newProxyInstance(SharedPreferences.class.getClassLoader(),new Class[]{SharedPreferences.class,SharedPreferences.Editor.class},(p,m,a)->{
   switch(m.getName()){
    case "getAll":return disk;
    case "getBoolean":case "getLong":return disk.getOrDefault(a[0],a[1]);
    case "putBoolean":case "putLong":disk.put((String)a[0],a[1]);return p;
    case "edit":return p;
    case "remove":disk.remove(a[0]);return p;
    case "apply":return null;
    case "clear":disk.clear();return p;
    default:throw new AssertionError(m.getName());
   }
  });
 }
 static void learn()throws Exception{
  ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  Learning l=new Learning(mock());
  check(Learning.allowed(1,0)&&!Learning.allowed(1,0x1000000)&&!Learning.allowed(0x80001,0));
  for(int t:new int[]{0,18,129,145,225})check(!Learning.allowed(t,0));
  List<Choice> plain=e.suggest("7288");check(plain.get(0).word.equals("你好"));
  check(plain.stream().anyMatch(c->c.word.equals("妳好")));
  l.remember("7288","你好");l.remember("7288","妳好");check(l.rank(e,"7288",plain).get(0).word.equals("你好"));
  l.remember("ㄋㄧˇㄏㄠˇ","妳好");
  check(l.rank(e,"7288",plain).get(0).word.equals("妳好"));
  check(e.expanded("7288",l.rank(e,"7288",plain)).get(0).word.equals("妳好"));
  check(!disk.toString().contains("妳好")&&!disk.toString().contains("ㄋ"));
  l=new Learning(mock());check(l.rank(e,"7288",plain).get(0).word.equals("妳好"));
  l.remember("7288","你好");
  check(l.rank(e,"7288",plain).get(0).word.equals("你好"));
  l.remember("29826","迎新");l.remember("29826","迎新");
  check(l.rank(e,"29826",e.suggest("29826")).get(0).word.equals("迎新"));
  String narrow="ㄍㄥˉ826";
  check(l.rank(e,narrow,e.suggest(narrow)).stream().noneMatch(c->c.word.equals("迎新")));
  String rare=e.expanded("05",e.suggest("05")).get(125).word;
  check(e.suggest("05").stream().noneMatch(c->c.word.equals(rare)));
  l.remember("05",rare);l.remember("05",rare);
  check(l.rank(e,"05",e.suggest("05")).get(0).word.equals(rare));
  l.enable(false);l=new Learning(mock());int size=l.scores.size();
  l.remember("8","測試");check(l.scores.size()==size&&l.rank(e,"7288",plain)==plain);
  l.clear();l=new Learning(mock());check(l.scores.isEmpty()&&!l.enabled);
  l.enable(true);
  for(int n=0;n<1040;n++)l.remember("72","測"+n);
  check(new Learning(mock()).scores.size()==1024);
  l.clear();check(new Learning(mock()).rank(e,"7288",plain)==plain);
  System.out.println("Learning: two taps, recency, reloading, filters, rare choices, protected fields, pause/reset and bound OK.");
 }
 public static void main(String[] args)throws Exception{gestures();learn();}
}
