package tw.nine;
import android.content.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.graphics.drawable.ColorDrawable;
import java.util.*;
import java.io.*;
public final class Local {
 static final String ORIGINAL="nine-original-5";
 static boolean enabled,loading,alpha;
 static final Preedit preview=new Preedit();
 public static boolean selection(int from,int to,int start,int end){
  if(!enabled)return false;
  Suggestions.selection(from,to,start,end);
  QuickAdd.selection(from,to,start);
  if(preview.moved(from,to,start,end)){
   QuickAdd.clear(false);
   preview.finish();input="";update();
  }
  return true;
 }
 // Process-only diagnostic flags. Never retain key codes or coordinates.
 static boolean hit,groupReceived,candidatesReady;
 static String state(){
  return "左側讀音欄　"+(rails.isEmpty()?"未掛載":"已掛載")+"\n按鍵範圍判定　"+(hit?"已命中":"尚未命中")+"\n離線注音　"+(candidatesReady?"已產生候選":groupReceived?"已收到按鍵":"尚未收到按鍵");
 }
 static ZhuyinEngine engine;
 static List<PersonalDictionary.Entry> personal;
 static List<ZhuyinEngine.Choice> choices=Collections.emptyList();
 static String input="";
 static final Set<ReadingRail> rails=Collections.newSetFromMap(new WeakHashMap<ReadingRail,Boolean>());
 static List<String> readings=Collections.emptyList();
 static void refreshRails(){for(ReadingRail r:new ArrayList<>(rails))r.render();}
 static void chooseReading(String syllable){
  input=Reading.choose(input,syllable);update();
 }
 static void setTone(char tone){
  input=Reading.tone(input,tone);update();
 }
 static void unlock(){input=Reading.unlock(input);update();}
 static PopupWindow panel;
 static PanelMode mode=PanelMode.ZHUYIN;
 public static void finish(){Suggestions.clear(false);QuickAdd.clear(false);Tap.clear();preview.finish();dismiss();input="";choices=Collections.emptyList();readings=Collections.emptyList();refreshRails();}
 static void dismiss(){
  Suggestions.clear(false);KeyPreview.hide();CandidatePanel.close();RepeatDelete.cancelAll();
  PopupWindow previous=panel;panel=null;
  boolean refresh=mode!=PanelMode.ZHUYIN;
  mode=PanelMode.ZHUYIN;
  if(previous!=null)previous.dismiss();
  if(refresh)Bar.refresh();
 }
 static void language(){
  if(mode.languageTarget()==PanelMode.ZHUYIN)dismiss();
  else open((View)Bar.view,false,false);
 }
 static void numbers(){
  if(mode.canOpenDigits())open((View)Bar.view,true,false);
 }
 static boolean prefersLocal(Context c){return !c.getFileStreamPath(ORIGINAL).exists();}
 static void start(Context c){
  finish();
  enabled=prefersLocal(c);
  alpha=Bar.view!=null&&Bar.view.getClass().getSimpleName().contains("Alpha");
  if(!enabled){Bar.refresh();return;}
  Suggestions.load(c);
  update();
  if(engine!=null||loading)return;
  loading=true;
  Context app=c.getApplicationContext();
  new Thread(()->{
   try{
    HanDisplay.warm(app);
    ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(app.getAssets().open("lexicon.tsv"),"UTF-8"));
    new android.os.Handler(app.getMainLooper()).post(()->{engine=e;loading=false;if(enabled)update();});
   }catch(Exception err){new android.os.Handler(app.getMainLooper()).post(()->{loading=false;if(enabled)Bar.toast("離線詞庫載入失敗");});}
  },"NineLexicon").start();
 }
 static void update(){
  CandidatePanel.close();
  if(engine!=null&&Bar.ime!=null){
   try{
    List<PersonalDictionary.Entry> p=DictionaryStore.get(Bar.ime).entries();
    if(personal!=p){engine.setPersonalEntries(p);personal=p;}
   }catch(IOException ignored){}
  }
  choices=engine==null?Collections.emptyList():engine.suggest(input);
  if(engine!=null&&!input.isEmpty()){
   Learning l=Learning.current();
   if(l!=null)choices=l.rank(engine,input,choices);
  }
  readings=engine==null?Collections.emptyList():engine.readings(input,choices);
  if(enabled&&Bar.ime!=null){
   EditorInfo info=Bar.ime.getCurrentInputEditorInfo();
   if(info!=null&&Preedit.allowed(info.inputType))preview.show(ic(),Preedit.display(input,choices));
   else preview.finish();
  }
  refreshRails();
  if(groupReceived&&!input.isEmpty()&&!choices.isEmpty())candidatesReady=true;
  Bar.refresh();
 }
 static InputConnection ic(){
  if(Bar.ime==null)return null;
  return Bar.ime instanceof Preedit.Editor?((Preedit.Editor)Bar.ime).nineConnection():Bar.ime.getCurrentInputConnection();
 }
 static boolean commit(String text){
  Suggestions.clear(true);
  QuickAdd.clear(true);
  return preview.replace(ic(),text);
 }
 static void select(ZhuyinEngine.Choice c){accept(c,true,false);}
 static void accept(ZhuyinEngine.Choice c,boolean manual,boolean space){
  String source=input,text=c.word();
  int n=c.consumed();
  if(n<=0||n>source.length()||!preview.replace(ic(),text))return;
  if(manual){
   Learning l=Learning.current();if(l!=null)l.remember(source.substring(0,n),text);
  }
  input=source.substring(n);
  if(manual||space)Suggestions.accepted(text,!input.isEmpty());
  else Suggestions.clear(false);
  if(manual||space)QuickAdd.record(c,!input.isEmpty(),manual);
  else QuickAdd.clear(false);
  update();
 }
 static void direct(String symbol){
  if(!enabled||ic()==null||symbol.length()!=1||!Reading.literal(symbol.charAt(0)))return;
  if(Voice.ready())Voice.clear();
  if(flush()&&commit(symbol))Bar.refresh();
 }
 static boolean flush(){return flush(false);}
 static boolean flush(boolean space){
  while(!input.isEmpty()){
   if(choices.isEmpty()){Bar.toast("請先選字或按退格");return false;}
   int size=input.length();
   accept(choices.get(0),false,space);
   if(size==input.length())return false;
  }
  return true;
 }
 static void delete(){
  if(Suggestions.erase())return;
  Suggestions.clear(true);
  QuickAdd.clear(true);
  if(!input.isEmpty()){input=Reading.erase(input);update();return;}
  InputConnection c=ic();if(c==null)return;
  CharSequence selected=c.getSelectedText(0);
  if(selected!=null&&selected.length()>0)c.commitText("",1);
  else if(!c.deleteSurroundingTextInCodePoints(1,0))Bar.ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
 }
 static void enter(){Suggestions.clear(true);QuickAdd.clear(true);if(flush()&&!Bar.ime.sendDefaultEditorAction(true))Bar.ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);}
 static void append(String s){if(input.length()<ZhuyinEngine.MAX_INPUT){if(input.isEmpty()){Suggestions.typing();QuickAdd.beforeTyping();}input=Reading.append(input,s);update();}}
 static void dictionary(){
  QuickAdd.clear(true);
  if(Bar.ime!=null)Bar.ime.startActivity(new Intent(Bar.ime,DictionaryActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 }
 public static boolean punctuation(CharSequence text){
  if(!enabled)return false;
  if(text!=null&&flush())commit(text.toString());
  return true;
 }
 static int group(int code,CharSequence label){
  if(label!=null)for(int i=0;i<10;i++)if(label.toString().contains(ZhuyinEngine.GROUPS[i]))return i;
  return -1;
 }
 public static void voice(){Suggestions.clear(true);Voice.start("zh-TW");}
 public static boolean send(View view,int code,CharSequence label){
  hit=true;
  if(code==6999){voice();return true;}
  if(!enabled)return false;
  if(Bar.ime==null||ic()==null)return true;
  int g=group(code,label);
  if(g<0&&code>=48&&code<=57&&!alpha&&view.getClass().getSimpleName().contains("Chinese")&&(label==null||label.length()>1))g=code-48;
  if(g>=0){if(Voice.ready())Voice.clear();groupReceived=true;append(Integer.toString(g));return true;}
  switch(code){
   case 8:delete();break;
   case 10:enter();break;
   case 32:if(input.isEmpty())commit(" ");else flush(true);break;
   case 6998:case 0xaa37:QuickAdd.clear(true);Bar.picker();break;
   case 0xb7b:case 0xb7d:case 0xfee:if(flush())open(view,false,false);break;
   case 0xfed:if(flush())open(view,true,false);break;
   case 0xfe4:open(view,false,true);break;
   default:
    if(code>=0x3105&&code<=0x3129)append(String.valueOf((char)code));
    else if(code>=33&&code<127||code>=0x3000&&code<=0x303f||code>=0xff01&&code<=0xff60){if(flush())commit(String.valueOf((char)code));}
    else if(label!=null&&label.length()==1&&flush())commit(label.toString());
    else Bar.toast("請使用右側切換鍵");
  }
  return true;
 }
 static int dp(Context c,int x){return Math.round(c.getResources().getDisplayMetrics().density*x);}
 static TextView button(LinearLayout row,String text,int width,int size,Runnable run){
  TextView t=new TextView(row.getContext());t.setText(HanDisplay.format(t,text));t.setGravity(Gravity.CENTER);
  t.setTextSize(size);t.setTextColor(0xff102d37);KeyPanel.feedback(t,0xffeaeaea);
  t.setOnClickListener(v->run.run());t.setSingleLine();
  row.addView(t,new LinearLayout.LayoutParams(width==0?0:dp(row.getContext(),width),-1,width==0?1:0));
  return t;
 }
 static void render(Bar b){
  b.setBackgroundColor(0xffeaeaea);
  if(input.isEmpty()){
   if(Voice.ready()){Voice.render(b);return;}
   if(!b.zh){button(b,"詞典",48,14,Local::dictionary);button(b,"貼上",48,14,Paste::tap);return;}
   if(Suggestions.render(b))return;
   QuickAdd.render(b);
   button(b,"貼上",0,15,Paste::tap);
   button(b,"詞典",0,15,()->{dismiss();dictionary();});
   button(b,mode.languageLabel(),0,15,Local::language);
   TextView numeric=button(b,"123",0,15,Local::numbers);
   if(!mode.canOpenDigits()){
    numeric.setEnabled(false);numeric.setClickable(false);
    numeric.setTextColor(0xff35695c);KeyPanel.feedback(numeric,0xffd6e8e3);
    numeric.setContentDescription("目前為數字鍵盤");
   }
   button(b,"收起",0,15,()->{dismiss();Bar.ime.requestHideSelf(0);});
   return;
  }
  HorizontalScrollView scroll=new HorizontalScrollView(b.getContext());
  LinearLayout row=new LinearLayout(b.getContext());
  row.setBackgroundColor(0xffcecece);
  scroll.setHorizontalScrollBarEnabled(false);
  scroll.addView(row,-2,-1);b.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  if(engine==null)button(row,"載入中",80,15,()->{});
  int pos=0;
  for(ZhuyinEngine.Choice c:choices){
   TextView t=button(row,c.word(),Math.max(45,19+c.word().codePointCount(0,c.word().length())*24),23,()->select(c));
   t.setTextColor(pos++==0?0xff008e4b:0xff696969);
   t.setAutoSizeTextTypeUniformWithConfiguration(11,23,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   t.setIncludeFontPadding(false);
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)t.getLayoutParams();
   lp.rightMargin=Math.max(1,Math.round(b.getResources().getDisplayMetrics().density*.5f));t.setLayoutParams(lp);
   t.setContentDescription(c.word()+" "+ZhuyinEngine.displayReading(c.reading()));
  }
  String locked=Reading.locked(input);
  if(choices.isEmpty()&&engine!=null){
   if(locked.isEmpty())button(row,"請退格",78,14,Local::delete);
   else button(row,"無符合字，請改聲調",148,14,Local::unlock);
  }
  if(!locked.isEmpty()){
   int end=Reading.end(input,Reading.start(input));
   char mark=input.charAt(end);
   String label=locked+(ZhuyinEngine.TONES.indexOf(mark)<0?"":String.valueOf(mark));
   TextView tag=button(b,label+" ↶",Math.max(61,19+label.length()*15),14,Local::unlock);
   tag.setTextColor(0xff006855);KeyPanel.feedback(tag,0xffdeeee9);
   tag.setContentDescription(label+"，重選讀音");
  }
  boolean expanded=CandidatePanel.visible();
  TextView expand=button(b,expanded?"×":"›",38,30,()->CandidatePanel.toggle(b));
  expand.setContentDescription(expanded?"收合選字清單":"展開選字清單");
  expand.setTextColor(0xff008e4b);expand.setIncludeFontPadding(false);
  KeyPanel.feedback(expand,0xffeaeaea);
 }
 static void open(View anchor,boolean num,boolean upper){
  if(anchor==null||anchor.getWindowToken()==null||anchor.getWidth()==0||!flush())return;
  QuickAdd.clear(true);
  Suggestions.clear(true);
  PanelMode next=num?PanelMode.DIGITS:PanelMode.ENGLISH;
  if(panel!=null&&panel.isShowing()){
   if(mode==next)return;
   RepeatDelete.cancelAll();
   KeyPanel.fill((LinearLayout)panel.getContentView(),anchor,num,upper);
   mode=next;Bar.refresh();return;
  }
  dismiss();
  LinearLayout body=KeyPanel.build(anchor,num,upper);
  PopupWindow win=new PopupWindow(body,anchor.getWidth(),anchor.getHeight(),false);
  win.setBackgroundDrawable(new ColorDrawable(0xffebefef));
  win.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
  // Keep the non-focusable window alive while the toolbar handles a press.
  win.setOutsideTouchable(false);
  win.setAnimationStyle(0);
  win.setOnDismissListener(()->{
   if(panel==win){
    Suggestions.clear(false);RepeatDelete.cancelAll();panel=null;mode=PanelMode.ZHUYIN;Bar.refresh();
   }
  });
  try{
   win.showAsDropDown(anchor,0,-anchor.getHeight(),Gravity.START);
   if(win.isShowing()){panel=win;mode=next;Bar.refresh();}
  }catch(WindowManager.BadTokenException e){win.dismiss();}
 }
}
