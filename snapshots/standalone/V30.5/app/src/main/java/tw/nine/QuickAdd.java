package tw.nine;

import android.content.Context;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.*;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class QuickAdd {
 private static final PhraseDraft draft=new PhraseDraft();
 private static final ExecutorService io=Executors.newSingleThreadExecutor();
 private static InputConnection owner;
 private static int cursor=-1,serial;
 private static boolean allowed(){
  if(!Local.enabled||Local.alpha||Bar.ime==null||Local.mode!=PanelMode.ZHUYIN)return false;
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  return e!=null&&Learning.allowed(e.inputType,e.imeOptions);
 }
 static void clear(boolean repaint){
  boolean visible=draft.offer!=null&&Local.input.isEmpty();
  draft.clear();owner=null;cursor=-1;serial++;
  if(repaint&&visible)Bar.refresh();
 }
 static void selection(int start,int end,int composingStart){
  if(owner==null||!Local.input.isEmpty()||composingStart>=0)return;
  if(start!=end||(cursor>=0&&start!=cursor))clear(true);
  else cursor=start;
 }
 static PhraseDraft snapshot(){
  PhraseDraft d=new PhraseDraft();
  if(owner==Local.ic()){
   d.word=draft.word;d.reading=draft.reading;d.remaining=draft.remaining;d.parts=draft.parts;d.last=draft.last;
  }
  return d;
 }
 static void restore(PhraseDraft d){
  clear(false);
  if(d.parts!=0&&allowed()){
   owner=Local.ic();draft.word=d.word;draft.reading=d.reading;draft.parts=d.parts;
   draft.remaining=d.remaining;draft.last=SystemClock.uptimeMillis();
  }
 }
 static void beforeTyping(){
  if(draft.parts==0)return;
  if(owner!=Local.ic()||draft.expired(SystemClock.uptimeMillis()))clear(false);
  else {draft.offer=null;cursor=-1;serial++;}
 }
 static void record(ZhuyinEngine.Choice c,boolean more,boolean manual){
  if(!allowed()||Local.engine==null){clear(false);return;}
  InputConnection ic=Local.ic();
  if(ic==null){clear(false);return;}
  if(owner!=ic)clear(false);
  draft.add(c,more,manual,true,SystemClock.uptimeMillis(),Local.engine);
  cursor=-1;owner=draft.parts==0?null:ic;
  final int ticket=++serial;
  if(owner!=null&&!more)new Handler(Bar.ime.getMainLooper()).postDelayed(()->{
   if(ticket==serial&&Local.input.isEmpty())clear(true);
  },15000);
 }
 private static boolean current(PersonalDictionary.Entry entry){
  return draft.offer==entry&&Local.input.isEmpty()&&allowed()&&owner!=null&&owner==Local.ic();
 }
 static void render(Bar b){
  final PersonalDictionary.Entry entry=draft.offer;
  if(entry==null||!current(entry))return;
  TextView tag=Local.button(b,entry.word()+" ➕",0,16,()->save(entry));
  LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)tag.getLayoutParams();
  if(Suggestions.predicting()){lp.width=Local.dp(b.getContext(),Math.min(105,42+entry.word().length()*16));lp.weight=0;}else lp.weight=2.5f;tag.setLayoutParams(lp);
  tag.setEllipsize(TextUtils.TruncateAt.MIDDLE);
  tag.setTextColor(Theme.accentInk(b.getContext()));KeyPanel.feedback(tag,Theme.accentBg(b.getContext()));
  tag.setContentDescription("加入個人詞典，"+entry.word()+"，"+ZhuyinEngine.displayReading(entry.reading()));
  Local.button(b,"×",30,19,()->{if(draft.offer==entry)clear(true);}).setContentDescription("略過新增詞彙");
 }
 private static void save(PersonalDictionary.Entry entry){
  if(!current(entry))return;
  clear(true);
  persist(entry);
 }
 static void persist(PersonalDictionary.Entry entry){
  final Context app=Bar.ime.getApplicationContext();
  final Handler main=new Handler(app.getMainLooper());
  io.execute(()->{
   String message;
   try{
    message=DictionaryStore.get(app).addFirst(entry)?"已加入個人詞典":"詞典已有這個詞";
   }catch(IllegalArgumentException full){message="詞典已滿，請先整理個人詞典";}
   catch(IOException|RuntimeException ex){message="無法寫入個人詞典，請檢查儲存空間";}
   final String result=message;
   main.post(()->{
    Toast.makeText(app,result,Toast.LENGTH_SHORT).show();
    if(LatinTerms.literal(entry))Suggestions.dictionaryChanged();
    // If the next word has already been started, make the completed write visible
    // without closing a picker or interrupting any live gesture.
    if(Local.enabled&&Bar.ime!=null&&Local.engine!=null&&!Local.input.isEmpty()
        &&!CandidatePanel.visible()&&Local.mode==PanelMode.ZHUYIN)Local.update();
   });
  });
 }
}
