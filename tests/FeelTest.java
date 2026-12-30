package tw.nine;
import android.view.inputmethod.InputConnection;
import java.io.*;
import java.util.*;
import java.lang.reflect.Proxy;
public class FeelTest{
 static void check(boolean good){if(!good)throw new AssertionError(Local.input);}
 static String render(){return Preedit.display(Local.input,Local.choices);}
 static void type(String s){Local.input=s;Local.update();}
 static class Box{
  String text="Hi ",composing="";
  InputConnection ic=(InputConnection)Proxy.newProxyInstance(InputConnection.class.getClassLoader(),new Class[]{InputConnection.class},(p,m,args)->{
   switch(m.getName()){
    case "setComposingText":composing=args[0].toString();return true;
    case "commitText":text+=args[0];composing="";return true;
    case "finishComposingText":text+=composing;composing="";return true;
    default:throw new AssertionError(m.getName());
   }
  });
 }
 public static void main(String[] args)throws Exception{
  Local.engine=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  Preedit edit=new Preedit();Box box=new Box();
  for(String s:new String[]{"7","72","728","7288"}){
   type(s);String t=render();System.out.println(s+" -> "+t);
   check(t.replace("_","").length()==s.length());edit.show(box.ic,t);
  }
  check(box.composing.equals("ㄋㄧ_ㄏㄠ")&&box.text.equals("Hi "));
  check(edit.movedStart(box.ic,7,7,8,8,3,8)==-1&&edit.movedStart(box.ic,8,8,4,4,3,8)==3);
  check(edit.movedStart(box.ic,8,8,4,4,-1,-1)==-1);
  edit.selection(box.ic,8,8,3,8);
  check(edit.movedStart(box.ic,8,8,4,4,-1,-1)==3);
  check(edit.movedStart(new Box().ic,8,8,4,4,3,8)==-1);
  check(edit.movedStart(box.ic,6,6,4,4,-1,-1)==-1);
  check(CursorMode.read("unknown")==CursorMode.UNDO);
  check(edit.replace(box.ic,"你好"));edit.show(box.ic,"");check(box.text.equals("Hi 你好")&&box.composing.isEmpty());
  type("72ˇ88ˇ");check(render().equals("ㄋㄧˇ_ㄏㄠˇ"));
  type("29826");check(render().equals("ㄍㄥ_ㄒㄧㄣ"));
  Local.chooseReading("ㄧㄥ");check(render().equals("ㄧㄥ_ㄒㄧㄣ"));Local.setTone('ˊ');check(render().equals("ㄧㄥˊ_ㄒㄧㄣ"));
  Local.chooseReading("ㄒㄧㄣ");check(render().equals("ㄧㄥˊ_ㄒㄧㄣ"));Local.setTone('ˉ');check(render().equals("ㄧㄥˊ_ㄒㄧㄣˉ"));
  type("7288");edit.show(box.ic,render());edit.replace(box.ic,"你");type("88");edit.show(box.ic,render());check(box.composing.equals("ㄏㄠ"));
  Local.delete();edit.show(box.ic,render());Local.delete();edit.show(box.ic,render());
  check(box.text.equals("Hi 你好你")&&box.composing.isEmpty());
  type("1");edit.show(box.ic,render());edit.replace(box.ic,"ㄅ");check(box.text.equals("Hi 你好你ㄅ"));
  check(Preedit.allowed(1)&&!Preedit.allowed(0)&&!Preedit.allowed(129)&&!Preedit.allowed(145)&&!Preedit.allowed(225)&&!Preedit.allowed(18));
  for(int i=0;i<3;i++)check(KeyPanel.LETTERS[i].length()==KeyPanel.ALT[i].length());
  check(KeyPanel.LETTERS[1].equals("asdfghjkl")&&Arrays.stream(KeyPanel.BOTTOM).sum()==100);
  check(String.join(" ",KeyPanel.LABELS).equals("swype ?123 中En ,   . enter"));
  System.out.println("composition, tones, candidate replacement, partial commits, deletion, field flags and QWERTY checks OK");
 }
}
