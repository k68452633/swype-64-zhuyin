package tw.nine;
import java.util.*;
import java.io.*;
import android.view.inputmethod.InputConnection;
import java.lang.reflect.Proxy;

public class SixteenTest {
 static void ok(boolean good,String message){if(!good)throw new AssertionError(message);}
 static class Editor {
  String text="",composition="",selected="";
  boolean composing=true;
  InputConnection ic=(InputConnection)Proxy.newProxyInstance(InputConnection.class.getClassLoader(),new Class[]{InputConnection.class},(p,m,args)->{
   switch(m.getName()){
    case "setComposingText":if(!composing)return false;composition=args[0].toString();return true;
    case "getTextBeforeCursor":String s=text+composition;return s.substring(Math.max(0,s.length()-(int)args[0]));
    case "getSelectedText":return selected;
    case "commitText":text+=args[0];composition="";return true;
    case "finishComposingText":text+=composition;composition="";return true;
    default:throw new AssertionError(m.getName());
   }
  });
 }
 static void type(WordBuffer b,Editor box,String raw){
  for(char ch:raw.toCharArray())ok(b.type(box.ic,""+ch),"typing");
 }
 public static void main(String[] args)throws Exception{
  ok(KeyPanel.LABELS.length==6&&!Arrays.asList(KeyPanel.LABELS).contains("mic")&&KeyPanel.BOTTOM[3]==30&&KeyPanel.BOTTOM[0]==19&&KeyPanel.BOTTOM[1]==16,"English bottom");
  ok(KeyPanel.NUMBERS[1][4].equals("切換")&&KeyPanel.NUMBERS[2][4].equals("mic"),"numeric picker and mic");
  ok(KeyPanel.ALT[2].charAt(0)=='-'&&KeyPanel.ALT[2].substring(1).equals("!#=/+?"),"Z has hyphen alternate; other hints unchanged");
  NextWords z=new NextWords(new FileReader("app/src/main/assets/next16.tsv"));
  List<String> first=Arrays.asList("的","起床","在","九點","七點","八點");
  ok(z.suggest("早上").subList(0,6).equals(first),"早上");
  ok(z.suggest(NextWords.append("今天","早上")).contains("起床"),"context fallback");
  ok(z.suggest(NextWords.append("早上","起床")).get(0).equals("了"),"chain");
  ok(z.suggest("今天").contains("下午")&&z.suggest("謝謝").contains("你")&&z.suggest("明天早上").contains("七點"),"daily");
  ok(NextWords.append("𠀀一二三","四五六").equals("三四五六"),"trim");
  System.out.println("Chinese "+z.table.size()+" heads. 早上 -> "+first+" -> 起床 -> 了");
  Spell s=new Spell(new FileReader("app/src/main/assets/english16.tsv"));
  String[][] pairs={{"satarday","Saturday"},{"SATARDAY","SATURDAY"},{"saturday","Saturday"},{"teh","the"},{"recieve","receive"},{"helo","hello"},{"tommorow","tomorrow"},{"speling","spelling"},{"wrold","world"},{"frend","friend"},{"becuase","because"},{"adress","address"},{"keybord","keyboard"},{"andriod","Android"},{"Thier","Their"},{"aplication","application"}};
  for(String[] pair:pairs){
   List<String> choices=s.suggest(pair[0]);
   ok(choices.get(0).equals(pair[0])&&choices.get(1).equals(pair[1])&&s.highlight(pair[0],choices)==1,choices.toString());
  }
  ok(s.highlight("hello",s.suggest("hello"))==0&&s.suggest("welco").contains("welcome"),"exact and prefix");
  ok(s.distance("ab","ba",1)==1&&s.distance("saturday","satarday",2)==1,"distance");
  ok(!Suggestions.allowed(0x81,0)&&!Suggestions.allowed(0x91,0)&&!Suggestions.allowed(0xe1,0)&&!Suggestions.allowed(0x21,0)&&!Suggestions.allowed(0x11,0)&&!Suggestions.allowed(1,0x01000000)&&!Suggestions.allowed(0x80001,0)&&Suggestions.allowed(1,0),"field guards");
  Editor e=new Editor();e.text="On ";
  WordBuffer b=new WordBuffer();type(b,e,"satarday");
  ok(b.replace(e.ic,"satarday","Saturday")&&e.text.equals("On Saturday"),"replace");
  ok(!b.replace(e.ic,"satarday","Saturday")&&e.text.equals("On Saturday"),"no double insertion");
  e.text="";type(b,e,"satarday");b.finish(e.ic);e.ic.commitText(" ",1);
  ok(e.text.equals("satarday "),"space keeps input");
  type(b,e,"helx");ok(b.erase(e.ic)&&b.text.equals("hel"),"erase");type(b,e,"lo");
  ok(b.replace(e.ic,"hello","hello")&&e.text.equals("satarday hello"),"raw");
  type(b,e,"helo");e.composition="else";ok(!b.replace(e.ic,"helo","hello")&&e.text.endsWith("else"),"moved");
  type(b,e,"teh");e.selected="now";ok(!b.replace(e.ic,"teh","the"),"selection");e.selected="";
  Editor second=new Editor();type(b,e,"test");ok(!b.replace(second.ic,"test","rest"),"editor identity");b.finish(e.ic);
  second.composing=false;type(b,second,"hello");ok(second.text.equals("hello")&&b.text.isEmpty(),"fallback");
  System.out.println("English "+s.words.length+" words. "+pairs.length+" corrections, raw input, space, fallback, cursor, protected fields and stale editor OK");
 }
}
