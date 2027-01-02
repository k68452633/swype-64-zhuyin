package tw.nine;
import java.io.*;
import java.util.*;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.concurrent.*;
import android.inputmethodservice.InputMethodService;
import android.os.*;
import android.content.Context;
import static tw.nine.SixteenTest.*;
public class CheckTerms {
 static class Service extends InputMethodService{
  File dir;
  @Override public Context getApplicationContext(){return this;}
  @Override public File getFilesDir(){return dir;}
  @Override public Looper getMainLooper(){return null;}
 }
 static Field field(Class<?> cls,String key)throws Exception{
  Field f=cls.getDeclaredField(key);f.setAccessible(true);return f;
 }
 static void waitIO(Class<?> cls,String key)throws Exception{
  ((ExecutorService)field(cls,key).get(null)).submit(()->{}).get(8,TimeUnit.SECONDS);
  while(!Handler.tasks.isEmpty())Handler.tasks.remove().run();
 }
 static int ticket()throws Exception{return field(Suggestions.class,"job").getInt(null);}
 static void keys(String raw){
  for(char c:raw.toCharArray()){
   if(Character.isDigit(c)){
    Local.mode=PanelMode.DIGITS;
    KeyPanel.numberKey(String.valueOf(c));
   }else{
    Local.mode=PanelMode.ENGLISH;Suggestions.letter(String.valueOf(c));
   }
  }
 }
 static void run(String address)throws Exception{
  Service s=new Service();s.dir=Files.createTempDirectory("nine-terms").toFile();
  Editor e=new Editor();Bar.ime=s;s.link=e.ic;Local.enabled=true;Local.mode=PanelMode.ENGLISH;
  field(Suggestions.class,"main").set(null,new Handler());
  field(Suggestions.class,"english").set(null,new Spell(new FileReader("app/src/main/assets/english16.tsv")));
  try{
   DictionaryStore d=DictionaryStore.get(s);
   PersonalDictionary.Entry zh=PersonalDictionary.entry("棒棒的","ㄅㄤˋ ㄅㄤˋ ㄉㄜ˙");
   ok(d.addFirst(zh),"old entry");
   s.editor.inputType=1;keys(address);
   waitIO(Suggestions.class,"worker");
   ok(e.composition.equals(address)&&Suggestions.items().get(0).word().equals(address),"full visible draft");
   ok(d.entries().size()==1&&DictionaryStore.literals().isEmpty(),"no automatic save");
   int seq=ticket();Suggestions.saveTerm(address,seq);Suggestions.saveTerm(address,seq);
   waitIO(QuickAdd.class,"io");
   ok(e.text.equals(address)&&e.composition.equals("")&&d.entries().size()==2,"no double commit");
   ok(!d.addFirst(PersonalDictionary.entry(address,"")),"no duplicate");
   field(DictionaryStore.class,"instance").set(null,null);d=DictionaryStore.get(s);
   ok(d.entries().get(1).equals(zh)&&d.entries().get(0).word().equals(address),"restart");
   StringWriter exported=new StringWriter();PersonalDictionary.write(exported,d.entries());
   List<PersonalDictionary.Entry> reloaded=PersonalDictionary.read(new ByteArrayInputStream(exported.toString().getBytes("UTF-8")));
   ok(reloaded.equals(d.entries()),"TSV round trip");
   for(int inputType:new int[]{1,0x21,0xd1,0x11}){
    s.editor.inputType=inputType;e.text="hello ";keys(address.substring(0,2).toUpperCase(Locale.ROOT));
    waitIO(Suggestions.class,"worker");
    ok(Suggestions.items().get(1).word().equals(address),"saved first "+inputType);
    Suggestions.pick(Suggestions.version(),address);
    ok(e.text.equals("hello "+address)&&e.composition.isEmpty(),"prefix replaced exactly once");
   }
   s.editor.inputType=1;e.text="";
   String code="AuTo+_09-22.alpha@example.org";
   keys(code+"x");ok(Suggestions.erase(),"backspace");ok(e.composition.equals(code),"long code");
   Suggestions.saveTerm(code,ticket());waitIO(QuickAdd.class,"io");
   ok(d.entries().size()==3&&e.text.equals(code),"long saved");
   keys("skip.");int stale=ticket();keys("x");Suggestions.saveTerm("skip.",stale);Local.commit(" ");
   ok(d.entries().size()==3&&Suggestions.items().isEmpty(),"stale action and boundary");
   keys("private");seq=ticket();e.composition="other";
   Suggestions.saveTerm("private",seq);waitIO(QuickAdd.class,"io");
   ok(d.entries().size()==3,"changed editor text");
   for(int t:new int[]{0x81,0x91,0xe1,0x12,0x80001}){
    s.editor.inputType=t;keys(address.substring(0,3));ok(Suggestions.items().isEmpty(),"sensitive");
   }
   s.editor.inputType=1;s.editor.imeOptions=0x01000000;
   keys("nolearn");ok(Suggestions.items().isEmpty(),"no learning");
   ok(d.delete(PersonalDictionary.entry(code,""))&&!LatinTerms.contains(DictionaryStore.literals(),code),"delete");
   ok(d.save(PersonalDictionary.entry(address,""),PersonalDictionary.entry("changed.example","")),"edit");
   ok(!LatinTerms.contains(DictionaryStore.literals(),address),"old address removed");
   ok(d.importEntries(reloaded).added()==1&&LatinTerms.contains(DictionaryStore.literals(),address),"import");
   ZhuyinEngine engine=new ZhuyinEngine(new FileReader("app/src/main/assets/lexicon.tsv"));
   ArrayList<PersonalDictionary.Entry> personal=new ArrayList<>(d.entries());
   personal.add(PersonalDictionary.entry(new String(Character.toChars(0x22528)),"ㄉㄜ"));
   engine.setPersonalEntries(personal);
   for(ZhuyinEngine.Choice x:engine.expandedForPick("17",engine.suggest("17")))ok(!ExcludedHan.contains(x.word()),"personal filter");
   ok("棒棒的".equals(engine.suggest("191917").get(0).word()),"Chinese still ranked");
   System.out.println("18 OK: cross-layout draft, explicit add, deduplication, real TSV file reload, prefix in 4 field types, no double insert, edit/delete/import, stale events, privacy guards, excluded characters and Chinese personal ranking.");
  }finally{
   Files.deleteIfExists(new File(s.dir,"personal-dictionary.tsv").toPath());
   Files.deleteIfExists(s.dir.toPath());
  }
 }
 public static void main(String[] args){
  try{run(args.length==0?"demo0907ab@example.org":args[0]);System.exit(0);}
  catch(Throwable e){e.printStackTrace();System.exit(1);}
 }
}
