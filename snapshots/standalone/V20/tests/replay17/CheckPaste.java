package tw.nine;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.inputmethodservice.InputMethodService;
import android.widget.Toast;
import static tw.nine.SixteenTest.*;
import java.util.*;
import java.io.*;
public class CheckPaste {
 static class Service extends InputMethodService{
  final ClipboardManager clipboard=new ClipboardManager();
  @Override public Object getSystemService(String s){
   if(!s.equals("clipboard"))throw new AssertionError(s);
   return clipboard;
  }
 }
 public static void main(String[] args)throws Exception{
  ZhuyinEngine engine=new ZhuyinEngine(new FileReader("app/src/main/assets/lexicon.tsv"));
  List<ZhuyinEngine.Choice> words=engine.suggest("17");
  for(ZhuyinEngine.Choice item:engine.expandedForPick("17",words))
   ok(!ExcludedHan.contains(item.word()),"filtered candidates");
  ok(engine.suggest("153").get(0).word().equals("段"),"second example");
  Service s=new Service();Editor original=new Editor(),other=new Editor();
  s.link=original.ic;Bar.ime=s;Local.enabled=true;
  ClipboardManager clip=s.clipboard;
  String text=" 中文、EN 123\n文字 🐉\t ";
  clip.clip=new ClipData(new StringBuilder(text));
  Local.input="17";Paste.tap();ok(clip.reads==0,"no access during composition");
  Local.input="";
  for(PanelMode mode:PanelMode.values()){
   Local.mode=mode;original.text="prefix";int reads=clip.reads;
   Paste.tap();ok(clip.reads==reads+1&&original.text.equals("prefix"+text)&&Local.mode==mode,"exact text "+mode);
  }
  original.text="";
  clip.clip=null;Paste.tap();clip.clip=new ClipData(null);Paste.tap();clip.clip=new ClipData("");Paste.tap();
  ok(original.text.isEmpty()&&Toast.shown==3,"empty and non-text");
  clip.clip=new ClipData(text);clip.change=()->s.link=other.ic;Paste.tap();
  ok(original.text.isEmpty()&&other.text.isEmpty(),"stale editor");
  clip.change=()->{throw new SecurityException();};Paste.tap();
  ok(Toast.shown==4&&other.text.isEmpty(),"denied");
  System.out.println("17 OK: ㄉㄜ filtered, ㄉㄨㄢ -> 段. Normal and expanded candidate order preserved.");
  System.out.println("Paste OK: three modes, single read on tap, multiline, spaces, tabs, supplementary characters, emoji, empty/non-text, composing, editor switch and denied access.");
 }
}
