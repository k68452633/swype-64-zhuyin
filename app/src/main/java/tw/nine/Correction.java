package tw.nine;
import android.view.inputmethod.*;
import android.os.Build;

/** One explicit undo. No backspace remapping or periodic reads of the editor. */
final class Correction {
 private static Correction last;
 private static final Runnable EXPIRE=()->clear(true);
 final InputConnection owner;
 final String source,remaining,word,prior;
 final PhraseDraft draft;
 final Learning.Change change;
 final AutoPhrases.Change phraseChange;
 int cursor=-1;
 private Correction(String keys,String tail,String value,String context,PhraseDraft snapshot,Learning.Change delta,AutoPhrases.Change phraseDelta){
  owner=Local.ic();source=keys;remaining=tail;word=value;prior=context;draft=snapshot;change=delta;phraseChange=phraseDelta;
 }
 static boolean allowed(){
  if(!Pulse.undo||!Local.enabled||Bar.current==null||Local.mode!=PanelMode.ZHUYIN||Bar.ime==null)return false;
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  return e!=null&&Suggestions.allowed(e.inputType,e.imeOptions);
 }
 static void offer(String source,String word,String prior,Learning.Change change,AutoPhrases.Change phraseDelta){
  clear(false);
  if(!allowed())return;
  Correction c=new Correction(source,Local.input,word,prior,QuickAdd.snapshot(),change,phraseDelta);
  last=c;
  Bar.current.postDelayed(EXPIRE,15000);
 }
 static void clear(boolean refresh){
  CursorEdit.clear(refresh);
  if(last==null)return;
  if(Bar.current!=null)Bar.current.removeCallbacks(EXPIRE);
  last=null;
  if(refresh)Bar.refresh();
 }
 static void selection(int a,int b,int cs,int ce){
  Correction c=last;if(c==null)return;
  if(a!=b||!c.current()){clear(true);return;}
  if(c.remaining.isEmpty()&&cs>=0)return;
  if(!c.remaining.isEmpty()&&(cs<0||ce!=b))return;
  if(c.cursor>=0&&c.cursor!=b)clear(true);else c.cursor=b;
 }
 boolean current(){
  return this==last&&allowed()&&owner!=null&&owner==Local.ic()&&remaining.equals(Local.input);
 }
 static void render(Bar b){
  Correction c=last;
  if(c!=null&&c.current())Bar.icon(b,"undo","復原選字",40,c::undo);
 }
 private int checkedEnd(String suffix){
  if(Build.VERSION.SDK_INT>=31){
   SurroundingText s=owner.getSurroundingText(suffix.length(),0,0);
   if(s!=null&&s.getOffset()>=0){
    int end=s.getSelectionEnd();
    if(s.getSelectionStart()!=end||end<suffix.length()||end>s.getText().length()
       ||!suffix.contentEquals(s.getText().subSequence(end-suffix.length(),end)))return -1;
    return s.getOffset()+end;
   }
  }
  ExtractedTextRequest req=new ExtractedTextRequest();req.hintMaxChars=suffix.length()+8;req.hintMaxLines=1;
  ExtractedText s=owner.getExtractedText(req,0);
  if(s==null||s.text==null||s.selectionEnd!=s.selectionStart||s.startOffset<0)return -1;
  int end=s.selectionEnd;
  if(end<suffix.length()||end>s.text.length()||!suffix.contentEquals(s.text.subSequence(end-suffix.length(),end)))return -1;
  return s.startOffset+end;
 }
 private void fail(){
  if(this==last){clear(true);Bar.toast("文字或游標已改變，無法復原");}
 }
 private void undo(){
  if(!current())return;
  boolean batch=false;
  try{
   owner.beginBatchEdit();batch=true;
   String suffix=word+Local.preview.shown();
   int end=checkedEnd(suffix);
   if(!current()||end<suffix.length()||(cursor>=0&&cursor!=end)){fail();return;}
   // Replace the exact committed word and any remaining inline phonetics as a single span.
   if(!owner.setComposingRegion(end-suffix.length(),end)){fail();return;}
   String display=Preedit.display(source,Local.engine.suggest(source));
   boolean restored=Local.keyboardPreview?owner.commitText("",1):owner.setComposingText(display,1);
   if(!restored){
    owner.finishComposingText();fail();return;
   }
   clear(false);
   if(!Local.keyboardPreview)Local.preview.adopt(owner,display);
   if(change!=null)change.revert();
   if(phraseChange!=null)phraseChange.revert();
   Local.input=source;
   Suggestions.resume(prior);
   QuickAdd.restore(draft);
   Local.update();
  }catch(RuntimeException unavailable){fail();}
  finally{if(batch)try{owner.endBatchEdit();}catch(RuntimeException disconnected){clear(false);}}
 }
}
