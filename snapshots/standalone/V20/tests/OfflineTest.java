package tw.nine;
import java.io.*;
import java.util.*;
public class OfflineTest {
 static void check(boolean v){if(!v)throw new AssertionError();}
 static byte[] field(int number,byte[] data)throws IOException{
  ByteArrayOutputStream b=new ByteArrayOutputStream();
  int id=number*8+2;
  if(id>=128){b.write(id|128);id>>=7;}
  b.write(id);check(data.length<128);b.write(data.length);b.write(data);return b.toByteArray();
 }
 static byte[] cat(byte[]... parts)throws IOException{
  ByteArrayOutputStream b=new ByteArrayOutputStream();for(byte[] p:parts)b.write(p);return b.toByteArray();
 }
 public static void main(String[] a)throws Exception{
  try(Reader r=new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8")){Local.engine=new ZhuyinEngine(r);}
  for(int i=0;i<10;i++){
   String s=ZhuyinEngine.GROUPS[i];
   check(Local.group(48+i,"\ufeff"+s)==i);
   Local.append(""+i);check(ZhuyinEngine.symbolsForSingleKey(Local.input).equals(s));
   Local.delete();check(Local.input.isEmpty());
  }
  for(char ch:"72ˇ88ˇ".toCharArray())Local.append(""+ch);
  check(Local.choices.stream().anyMatch(c->c.word().equals("你好")&&c.consumed()==6));
  System.out.println("72ˇ88ˇ matched 你好");
  StringWriter w=new StringWriter();
  PersonalDictionary.write(w,Collections.singletonList(PersonalDictionary.entry("九鍵測試","ㄋㄧˇ")));
  Local.engine.setPersonalEntries(PersonalDictionary.read(new ByteArrayInputStream(w.toString().getBytes("UTF-8"))));
  check(Local.engine.suggest("72ˇ").get(0).word().equals("九鍵測試"));
  System.out.println("10 key groups and dictionary reload OK");
 }
}
