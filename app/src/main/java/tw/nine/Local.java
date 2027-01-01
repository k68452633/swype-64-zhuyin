package tw.nine;
import android.content.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;

import java.util.*;
import java.io.*;
public final class Local {
 static boolean enabled,loading,alpha,keyboardPreview;
 static final Preedit preview=new Preedit();
 public static boolean selection(int oldStart,int oldEnd,int from,int to,int start,int end){
  if(!enabled)return false;
  DoubleSpace.selection();
  SelectAll.selection(from,to,start);
  Correction.selection(from,to,start,end);
  Suggestions.selection(from,to,start,end);
  QuickAdd.selection(from,to,start);
  CursorEdit.selection(from,to,start);
  if(!CursorEdit.move(oldStart,oldEnd,from,to,start,end))
   preview.selection(ic(),from,to,start,end);
  return true;
 }
 // Process-only diagnostic flags. Never retain key codes or coordinates.
 static boolean hit,groupReceived,candidatesReady;
 static String state(){
  return "左側讀音欄　"+(rails.isEmpty()?"未掛載":"已掛載")+"\n按鍵範圍判定　"+(hit?"已命中":"尚未命中")+"\n離線注音　"+(candidatesReady?"已產生候選":groupReceived?"已收到按鍵":"尚未收到按鍵");
 }
 static ZhuyinEngine engine;
 static List<PersonalDictionary.Entry> personal,automatic;
 static List<ZhuyinEngine.Choice> choices=Collections.emptyList();
 static String input="";
 static final Set<ReadingRail> rails=Collections.newSetFromMap(new WeakHashMap<ReadingRail,Boolean>());
 static List<String> readings=Collections.emptyList();
 static String toneOptions="";
 static void refreshRails(){for(ReadingRail r:new ArrayList<>(rails))r.render();}
 static void chooseReading(String syllable){Correction.clear(false);
  String next=Reading.choose(input,syllable);if(next.equals(input)&&atLimit())full();input=next;update();
 }
 // Repeated taps must stay on the selected syllable even with unconsumed keys after it.
 private static int activeTone=-1;
 static int toneIndex(){return activeTone>=0?activeTone:Reading.toneIndex(input);}
 static boolean choosingTone(){return enabled&&!alpha&&mode==PanelMode.ZHUYIN&&!input.isEmpty();}
 static void nextTone(){
  if(!choosingTone())return;
  int b=toneIndex();
  String tones=ZhuyinEngine.TONES;
  int current=b<input.length()?tones.indexOf(input.charAt(b)):-1;
  for(int step=1;step<=tones.length();step++){
   char mark=tones.charAt((current+step)%tones.length());
   if(toneOptions.indexOf(mark)>=0){setTone(mark);return;}
  }
 }
 static void setTone(char tone){
  int b=toneIndex();
  String next=Reading.tone(input,b,tone);
  if(next.equals(input)){if(b==input.length()&&atLimit())full();return;}
  if(toneOptions.indexOf(tone)<0)return;
  Correction.clear(false);
  input=next;
  update(b);
 }
 static void unlock(){Correction.clear(false);input=Reading.unlock(input);update();}
 static LinearLayout panel;
 static PanelMode mode=PanelMode.ZHUYIN;
 public static void finish(){DoubleSpace.clear();AutoPhrases.resetSession();SelectAll.clear(false);Correction.clear(false);Suggestions.clear(false);QuickAdd.clear(false);Tap.clear();preview.finish();dismiss();activeTone=-1;input="";choices=Collections.emptyList();readings=Collections.emptyList();toneOptions="";refreshRails();}
 static void dismiss(){
  DoubleSpace.clear();
  EmojiGesture.close();ClipboardPanel.close();Suggestions.clear(false);KeyPreview.hide();Marks.close();CandidateMenu.close();CandidatePanel.close();RepeatDelete.cancelAll();
  LinearLayout previous=panel;panel=null;
  boolean refresh=mode!=PanelMode.ZHUYIN;
  mode=PanelMode.ZHUYIN;
  if(previous!=null&&previous.getParent() instanceof ViewGroup){
   ViewGroup host=(ViewGroup)previous.getParent();
   host.removeView(previous);
   if(host.getChildCount()>0)host.getChildAt(0).setVisibility(View.VISIBLE);
  }
  if(refresh)Bar.refresh();
 }
 static void language(){
  if(mode.languageTarget()==PanelMode.ZHUYIN)dismiss();
  else open((View)Bar.view,false,false);
 }
 static void numbers(){
  if(mode.canOpenDigits())open((View)Bar.view,true,false);
  else symbols();
 }
 static void symbols(){
  if(panel==null||!(Bar.view instanceof View))return;
  RepeatDelete.cancelAll();
  Symbols.show(panel,(View)Bar.view,0);
  mode=PanelMode.ENGLISH;
  Bar.refresh();
 }
 static void start(Context c){
  finish();
  enabled=true;alpha=false;keyboardPreview=Pulse.keyboardPreview;
  Suggestions.load(c);
  update();
  if(engine!=null||loading)return;
  loading=true;
  Context app=c.getApplicationContext();
  new Thread(()->{
   try{
    ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(app.getAssets().open("lexicon.tsv"),"UTF-8"));
    try{e.setPhraseModel(new PhraseModel(app.getAssets().open("phrases23.bin")));}catch(IOException missing){/* Keep the lexicon available even if the optional table is damaged. */}
    new android.os.Handler(app.getMainLooper()).post(()->{engine=e;loading=false;if(enabled)update();});
   }catch(Exception err){new android.os.Handler(app.getMainLooper()).post(()->{loading=false;if(enabled)Bar.toast("離線詞庫載入失敗");});}
  },"NineLexicon").start();
 }
 static void update(){update(-1);}
 private static void update(int tone){
  activeTone=tone;
  Marks.close();CandidateMenu.close();CandidatePanel.close();
  if(engine!=null&&Bar.ime!=null){
   try{
    List<PersonalDictionary.Entry> p=DictionaryStore.get(Bar.ime).entries();
    if(personal!=p){engine.setPersonalEntries(p);personal=p;}
   }catch(IOException ignored){}
  }
  if(engine!=null){
   List<PersonalDictionary.Entry> a=AutoPhrases.choices();
   if(automatic!=a){engine.setAutoEntries(a);automatic=a;}
  }
  choices=engine==null?Collections.emptyList():engine.suggest(input);
  if(engine!=null&&!input.isEmpty()){
   Learning l=Learning.current();
   if(l!=null)choices=l.rank(engine,input,choices);
   choices=Suggestions.rerank(engine,input,choices,l);
  }
  readings=engine==null?Collections.emptyList():engine.readings(input,choices);
  toneOptions=engine==null||input.isEmpty()?"":engine.availableTones(input,toneIndex(),choices);
  List<ZhuyinEngine.Choice> strict=choices;
  if(engine!=null&&toneToleranceAllowed())choices=engine.suggestTolerant(input,strict);
  if(enabled&&Bar.ime!=null){
   EditorInfo info=Bar.ime.getCurrentInputEditorInfo();
   if(!keyboardPreview&&info!=null&&Preedit.allowed(info.inputType))preview.show(ic(),Preedit.display(input,strict));
   else preview.finish();
  }
  refreshRails();
  if(groupReceived&&!input.isEmpty()&&!choices.isEmpty())candidatesReady=true;
  Bar.refresh();
 }
 static boolean toneToleranceAllowed(){
  if(!Pulse.toneTolerance||!enabled||mode!=PanelMode.ZHUYIN||Bar.ime==null)return false;
  EditorInfo info=Bar.ime.getCurrentInputEditorInfo();
  return info!=null&&Suggestions.allowed(info.inputType,info.imeOptions);
 }
 static InputConnection ic(){
  if(Bar.ime==null)return null;
  return Bar.ime.getCurrentInputConnection();
 }
 static boolean commit(String text){
  DoubleSpace.clear();
  AutoPhrases.resetSession();
  SelectAll.clear(true);
  Correction.clear(true);
  Suggestions.clear(true);
  QuickAdd.clear(true);
  return preview.replace(ic(),text);
 }
 static void select(ZhuyinEngine.Choice c){accept(c,true,false);}
 static void accept(ZhuyinEngine.Choice c,boolean manual,boolean space){
  DoubleSpace.clear();
  if(c.corrected&&(!manual||!toneToleranceAllowed()||ZhuyinEngine.toneErrors(input,c.reading())!=1||c.consumed()!=input.length()))return;
  String source=input,text=c.word();
  int n=c.consumed();
  if(n<=0||n>source.length()||!preview.replace(ic(),text))return;
  String prior=Suggestions.prior();
  Learning.Change delta=null;
  if(manual&&!c.corrected){
   Learning l=Learning.current();
   if(l!=null)delta=l.learn(source.substring(0,n),text,Pulse.smart?prior:"");
  }
  AutoPhrases.Change phraseChange=AutoPhrases.record(c,prior,manual&&!c.corrected);
  input=source.substring(n);
  if(manual||space)Correction.offer(source,text,prior,delta,phraseChange);else Correction.clear(false);
  if(manual||space)Suggestions.accepted(text,!input.isEmpty());
  else Suggestions.clear(false);
  if((manual||space)&&!c.corrected)QuickAdd.record(c,!input.isEmpty(),manual);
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
   if(choices.isEmpty()||choices.get(0).corrected){Bar.toast("請先選字或按退格");return false;}
   int size=input.length();
   accept(choices.get(0),false,space);
   if(size==input.length())return false;
  }
  return true;
 }
 static void delete(){
  DoubleSpace.clear();
  AutoPhrases.resetSession();
  SelectAll.clear(true);
  Correction.clear(true);
  if(Suggestions.erase())return;
  Suggestions.clear(true);
  QuickAdd.clear(true);
  if(!input.isEmpty()){input=Reading.erase(input);update();return;}
  InputConnection c=ic();if(c==null)return;
  CharSequence selected=c.getSelectedText(0);
  if(selected!=null&&selected.length()>0)c.commitText("",1);
  else if(!Grapheme.erase(c))Bar.ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
 }
 static boolean canClearComposition(){return enabled&&mode==PanelMode.ZHUYIN&&!input.isEmpty()&&ic()!=null;}
 static void clearComposition(){
  if(!canClearComposition())return;
  if(!keyboardPreview&&!preview.clearActive(ic())){Bar.toast("無法確認組字範圍，請使用退格");return;}
  Correction.clear(false);Suggestions.clear(false);QuickAdd.clear(false);CursorEdit.clear(false);SelectAll.clear(false);
  input="";update();
 }
 static void enter(){
  DoubleSpace.clear();
  if(!input.isEmpty())return;
  SelectAll.clear(true);Correction.clear(true);Suggestions.clear(true);QuickAdd.clear(true);
  if(flush()&&!Bar.ime.sendDefaultEditorAction(true))Bar.ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
 }
 static void append(String s){DoubleSpace.clear();SelectAll.clear(false);Correction.clear(false);if(input.length()>=ZhuyinEngine.MAX_INPUT){full();return;}if(input.isEmpty()){Suggestions.typing();QuickAdd.beforeTyping();}input=Reading.append(input,s);update();}
 // V25: the composer keeps at most MAX_INPUT tokens (keys, tones and syllable marks).
 // Warn before it fills and explain why a key was ignored instead of dropping it silently.
 static final int WARN_LEFT=6;
 static final String FULL_HINT="已達連打上限，請先選字再繼續";
 static long fullNoticeAt;
 static int fullNotices;
 static int remaining(){return Math.max(0,ZhuyinEngine.MAX_INPUT-input.length());}
 static boolean atLimit(){return remaining()==0;}
 static boolean nearLimit(){return !input.isEmpty()&&remaining()<=WARN_LEFT;}
 static void full(){
  fullNotices++;
  if(Bar.ime==null)return;
  long now=System.currentTimeMillis();
  if(now-fullNoticeAt<1500)return;
  fullNoticeAt=now;Bar.toast(FULL_HINT);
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
 public static void voice(){Correction.clear(true);Suggestions.clear(true);Voice.start("zh-TW");}
 public static boolean send(View view,int code,CharSequence label){
  hit=true;
  if(code!=32)DoubleSpace.clear();
  if(code==6999){voice();return true;}
  if(!enabled)return false;
  if(Bar.ime==null||ic()==null)return true;
  int g=group(code,label);
  if(g<0&&code>=48&&code<=57)g=code-48;
  if(g>=0){if(Voice.ready())Voice.clear();groupReceived=true;append(Integer.toString(g));return true;}
  switch(code){
   case 8:delete();break;
   case 10:enter();break;
   case 32:DoubleSpace.space();break;
   case 6998:case 0xaa37:QuickAdd.clear(true);Bar.picker();break;
   case 0xb7b:
    if(choosingTone())nextTone();
    else open(Bar.view,false,false);
    break;
   case 0xb7d:case 0xfee:if(flush())open((View)Bar.view,false,false);break;
   case 0xfed:if(flush())open((View)Bar.view,true,false);break;
   case 0xfe4:open((View)Bar.view,false,true);break;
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
  Context c=row.getContext();
  TextView t=new TextView(c);t.setText(text);t.setGravity(Gravity.CENTER);
  t.setTextSize(size);t.setTextColor(Theme.barInk(c));KeyPanel.feedback(t,Theme.barBg(c));
  t.setOnClickListener(v->run.run());t.setSingleLine();
  row.addView(t,new LinearLayout.LayoutParams(width==0?0:dp(c,width),-1,width==0?1:0));
  return t;
 }
 static void render(Bar b){
  Context ctx=b.getContext();
  b.setBackgroundColor(Theme.barBg(ctx));
  boolean selecting=SelectAll.active();
  if(!selecting&&input.isEmpty()&&QuickAdd.render(b))return;
  if(!selecting){Correction.render(b);CursorEdit.render(b);}
  if(input.isEmpty()){
   if(!selecting){
    if(Suggestions.render(b))return;
   }
   Bar.icon(b,"paste","貼上",0,Paste::tap).setOnLongClickListener(ClipboardPanel::open);
   SelectAll.render(b);
   if(selecting){
    SelectAll.renderCopy(b);
    // Keep Settings and Hide in their regular positions; the 123 slot is empty.
    b.addView(new Space(ctx),new LinearLayout.LayoutParams(0,-1,1));
   }else{
    button(b,mode.languageLabel(),0,15,Local::language);
    TextView numeric=button(b,mode.numbersLabel(),0,15,Local::numbers);
    if(!mode.canOpenDigits())numeric.setContentDescription("切換符號鍵盤");
   }
   Bar.icon(b,"settings","設定",0,Bar::settings);
   Bar.icon(b,"hide","收起",0,()->{dismiss();Bar.ime.requestHideSelf(0);});
   return;
  }
  if(keyboardPreview&&Bar.ime!=null){
   EditorInfo info=Bar.ime.getCurrentInputEditorInfo();
   if(info!=null&&Preedit.allowed(info.inputType)){
    HorizontalScrollView strip=new HorizontalScrollView(ctx);
    strip.setHorizontalScrollBarEnabled(false);
    TextView text=new TextView(ctx);
    text.setSingleLine();text.setTextSize(15);text.setTextColor(Theme.accentInk(ctx));
    text.setText(Preedit.display(input,choices.isEmpty()||!choices.get(0).corrected?choices:Collections.emptyList()));
    text.setGravity(Gravity.CENTER_VERTICAL);
    text.setPadding(dp(ctx,5),0,dp(ctx,5),0);
    strip.setBackgroundColor(Theme.accentBg(ctx));
    strip.addView(text,-2,-1);
    b.addView(strip,new LinearLayout.LayoutParams(0,-1,0.5f));
    strip.post(()->strip.scrollTo(text.getWidth(),0));
   }
  }
  HorizontalScrollView scroll=new HorizontalScrollView(b.getContext());
  LinearLayout row=new LinearLayout(b.getContext());
  row.setBackgroundColor(Theme.barDivider(ctx));
  scroll.setHorizontalScrollBarEnabled(false);
  scroll.addView(row,-2,-1);b.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  if(engine==null)button(row,"載入中",80,15,()->{});
  int pos=0;
  final String snapshot=input;
  for(ZhuyinEngine.Choice c:choices){
   TextView t=button(row,c.caption(),Math.max(45,19+c.caption().codePointCount(0,c.caption().length())*(Pulse.candidateSp+1)),Pulse.candidateSp,()->{if(snapshot.equals(input))select(c);});
   t.setOnLongClickListener(v->{if(snapshot.equals(input))CandidateMenu.show(c,snapshot);return true;});
   t.setTextColor(pos++==0?Theme.primaryGreen(ctx):Theme.candidateInk(ctx));
   t.setAutoSizeTextTypeUniformWithConfiguration(11,Pulse.candidateSp,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   t.setIncludeFontPadding(false);
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)t.getLayoutParams();
   lp.rightMargin=Math.max(1,Math.round(b.getResources().getDisplayMetrics().density*.5f));t.setLayoutParams(lp);
   t.setContentDescription(c.description());
  }
  if(nearLimit()){
   int left=remaining();
   TextView cap=button(b,left==0?"已滿":"剩"+left,left==0?46:42,13,()->Bar.toast(left==0?FULL_HINT:"還可再輸入 "+left+" 個按鍵，聲調也算在內"));
   cap.setTextColor(left==0?Theme.fullInk(ctx):Theme.warnInk(ctx));
   KeyPanel.feedback(cap,left==0?Theme.fullBg(ctx):Theme.warnBg(ctx));
   cap.setContentDescription(left==0?FULL_HINT:"連打剩餘 "+left+" 個按鍵");
  }
  String locked=Reading.locked(input);
  if(choices.isEmpty()&&engine!=null){
   if(locked.isEmpty())button(row,"請退格",78,14,Local::delete);
   else button(row,"重選讀音",98,14,Local::unlock);
  }
  if(!locked.isEmpty()){
   int end=Reading.end(input,Reading.start(input));
   char mark=input.charAt(end);
   String label=locked+(ZhuyinEngine.TONES.indexOf(mark)<0?"":String.valueOf(mark));
   TextView tag=button(b,label+" ↶",Math.max(61,19+label.length()*15),14,Local::unlock);
   tag.setTextColor(Theme.activeTagInk(ctx));KeyPanel.feedback(tag,Theme.activeTagBg(ctx));
   tag.setContentDescription(label+"，重選讀音");
  }
  boolean expanded=CandidatePanel.visible();
  TextView expand=button(b,expanded?"×":"›",38,30,()->CandidatePanel.toggle(b));
  expand.setContentDescription(expanded?"收合選字清單":"展開選字清單");
  expand.setTextColor(Theme.primaryGreen(ctx));expand.setIncludeFontPadding(false);
  KeyPanel.feedback(expand,Theme.barBg(ctx));
 }
 static void open(View anchor,boolean num,boolean upper){
  if(!(anchor instanceof FrameLayout)||!flush())return;
  Correction.clear(false);
  FrameLayout host=(FrameLayout)anchor;
  QuickAdd.clear(true);
  PanelMode next=num?PanelMode.DIGITS:PanelMode.ENGLISH;
  if(panel!=null){
   if(mode==next)return;
   RepeatDelete.cancelAll();
   KeyPanel.fill(panel,anchor,num,upper);
  }else{
   Suggestions.clear(false);Marks.close();CandidateMenu.close();CandidatePanel.close();Tap.clear();
   panel=KeyPanel.build(anchor,num,upper);
   if(host.getChildCount()>0)host.getChildAt(0).setVisibility(View.INVISIBLE);
   host.addView(panel,new FrameLayout.LayoutParams(-1,-1));
  }
  mode=next;Bar.refresh();
 }
}
