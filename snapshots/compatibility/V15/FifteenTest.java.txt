package tw.nine;
import java.util.*;
import tw.nine.ZhuyinEngine.Choice;
public class FifteenTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void rows(int[] expected,String... words){
  List<Choice> list=new ArrayList<>();
  for(String s:words)list.add(new Choice(s,"",1));
  check(Arrays.equals(CandidatePanel.breaks(list,CandidatePanel.COLS),expected));
 }
 public static void main(String[] args){
  check(CandidatePanel.COLS==4&&CandidatePanel.LINES==5);
  rows(new int[]{0,4,8,9},"貴","鬼","歸","櫃","龜","桂","跪","規","軌");
  rows(new int[]{0,4,5},"大頭兵","吧","啊","大","把");
  rows(new int[]{0,2,6},"加賀歸西","家和歸西","一","家","加","改");
  rows(new int[]{0,3,5},"棒棒的","你好","好","四字詞彙","𠀀一二");
  check(CandidatePanel.span("𠀀一二",4)==1);
  check(CandidatePanel.span("一二三四五六七八九十壹貳參",4)==4);
  check(CandidatePanel.height(460,76,76)==536&&CandidatePanel.height(460,800,76)==460);
  check(CandidatePanel.side(658,86)==99);
  int count=0;
  for(int width:new int[]{320,360,412,658,720,1080,1440,1920}){
   int box=width/7;
   for(int center=0;center<=width;center++){
    int x=KeyPreview.xOffset(center,box,width);
    check(x>=0&&x+box<=width&&center>=x&&center<=x+box);
    count++;
   }
  }
  check(KeyPreview.allowed(1)&&!KeyPreview.allowed(0x81)&&!KeyPreview.allowed(0x91)&&!KeyPreview.allowed(0xe1)&&!KeyPreview.allowed(0x12));
  for(String line:KeyPanel.LETTERS)for(char c:line.toCharArray()){
   check(KeyPreview.printable(""+c)&&KeyPreview.printable(""+Character.toUpperCase(c)));
  }
  for(String[] page:Symbols.PAGES)for(String line:page)for(char c:line.toCharArray())check(KeyPreview.printable(""+c));
  for(String id:new String[]{"shift","delete","swype","?123","中En","ABC","enter"," ","mic","page1","page2","中"})check(!KeyPreview.printable(id));
  for(String id:new String[]{",",".","-","'","☺"})check(KeyPreview.printable(id));
  System.out.println("15 OK: 4 columns, 5 rows in portrait, long words, right close rail, "+count+" preview positions, both cases, both symbol pages, controls and protected fields");
 }
}
