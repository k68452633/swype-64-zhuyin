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
  ZhuyinEngine engine=new ZhuyinEngine(new FileReader("patch/assets/lexicon.tsv"));
  List<ZhuyinEngine.Choice> words=engine.suggest("17");
  ok(words.get(4).word().equals("𢔨")&&words.get(5).word().equals("𢔶"),"candidate order");
  for(int i:new int[]{4,5}){
   String w=words.get(i).word();
   ok(w.length()==2&&HanDisplay.group(w.codePointAt(0))==1,"supplementary");
   ok(CandidatePanel.span(w,4)==1,"one cell");
   ok(engine.expandedForPick("17",words).get(i).word().equals(w),"expanded");
  }
  ok(HanDisplay.group(0x3400)==0&&HanDisplay.group(0x4e00)==-1&&HanDisplay.group(0x1f600)==-1,"font ranges");
  ok(engine.suggest("153").get(0).word().equals("段"),"second example");
  Service s=new Service();Editor original=new Editor(),other=new Editor();
  s.link=original.ic;Bar.ime=s;Local.enabled=true;
  ClipboardManager clip=s.clipboard;
  String text=" 中文、EN 123\n𢔨𢔶 🐉\t ";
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
  System.out.println("17 OK: ㄉㄜ -> 𢔨 𢔶, ㄉㄨㄢ -> 段. Normal and expanded candidate order preserved.");
  System.out.println("Paste OK: three modes, single read on tap, multiline, spaces, tabs, supplementary characters, emoji, empty/non-text, composing, editor switch and denied access.");
 }
}
