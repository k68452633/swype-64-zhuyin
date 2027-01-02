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
 public static void finish(){dismiss();input="";choices=Collections.emptyList();readings=Collections.emptyList();refreshRails();}
 static void dismiss(){if(panel!=null){panel.dismiss();panel=null;}}
 static boolean prefersLocal(Context c){return !c.getFileStreamPath(ORIGINAL).exists();}
 static void start(Context c){
  finish();
  enabled=prefersLocal(c);
  alpha=Bar.view!=null&&Bar.view.getClass().getSimpleName().contains("Alpha");
  if(!enabled){Bar.refresh();return;}
  update();
  if(engine!=null||loading)return;
  loading=true;
  Context app=c.getApplicationContext();
  new Thread(()->{
   try{
    ZhuyinEngine e=new ZhuyinEngine(new InputStreamReader(app.getAssets().open("lexicon.tsv"),"UTF-8"));
    new android.os.Handler(app.getMainLooper()).post(()->{engine=e;loading=false;if(enabled)update();});
   }catch(Exception err){new android.os.Handler(app.getMainLooper()).post(()->{loading=false;if(enabled)Bar.toast("離線詞庫載入失敗");});}
  },"NineLexicon").start();
 }
 static void update(){
  if(engine!=null&&Bar.ime!=null){
   try{
    List<PersonalDictionary.Entry> p=DictionaryStore.get(Bar.ime).entries();
    if(personal!=p){engine.setPersonalEntries(p);personal=p;}
   }catch(IOException ignored){}
  }
  choices=engine==null?Collections.emptyList():engine.suggest(input);
  readings=engine==null?Collections.emptyList():engine.readings(input,choices);
  refreshRails();
  if(groupReceived&&!input.isEmpty()&&(!choices.isEmpty()||!ZhuyinEngine.symbolsForSingleKey(input).isEmpty()))candidatesReady=true;
  Bar.refresh();
 }
 static InputConnection ic(){return Bar.ime==null?null:Bar.ime.getCurrentInputConnection();}
 static boolean commit(String text){InputConnection c=ic();return c!=null&&c.commitText(text,1);}
 static void select(String text,int n){
  if(n<=input.length()&&commit(text)){input=input.substring(n);update();}
 }
 static boolean flush(){
  while(!input.isEmpty()){
   if(choices.isEmpty()){Bar.toast("請先選字或按退格");return false;}
   int size=input.length();
   ZhuyinEngine.Choice v=choices.get(0);select(v.word(),v.consumed());
   if(size==input.length())return false;
  }
  return true;
 }
 static void delete(){
  if(!input.isEmpty()){input=Reading.erase(input);update();return;}
  InputConnection c=ic();if(c==null)return;
  CharSequence selected=c.getSelectedText(0);
  if(selected!=null&&selected.length()>0)c.commitText("",1);
  else if(!c.deleteSurroundingTextInCodePoints(1,0))Bar.ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
 }
 static void enter(){if(flush()&&!Bar.ime.sendDefaultEditorAction(true))Bar.ime.sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);}
 static void append(String s){if(input.length()<ZhuyinEngine.MAX_INPUT){input=Reading.append(input,s);update();}}
 static void dictionary(){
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
 public static boolean send(View view,int code,CharSequence label){
  hit=true;
  if(!enabled)return false;
  if(Bar.ime==null||ic()==null)return true;
  int g=group(code,label);
  if(g<0&&code>=48&&code<=57&&!alpha&&view.getClass().getSimpleName().contains("Chinese")&&(label==null||label.length()>1))g=code-48;
  if(g>=0){groupReceived=true;append(Integer.toString(g));return true;}
  switch(code){
   case 8:delete();break;
   case 10:enter();break;
   case 32:if(input.isEmpty())commit(" ");else flush();break;
   case 6998:case 0xaa37:Bar.picker();break;
   case 0xb7b:case 0xb7d:case 0xfee:if(flush())open(view,false,false);break;
   case 0xfed:if(flush())open(view,true,false);break;
   case 0xfe4:open(view,false,true);break;
   default:
    if(code>=0x3105&&code<=0x3129)append(String.valueOf((char)code));
    else if(code>=33&&code<127||code>=0x3000&&code<=0x303f||code>=0xff01&&code<=0xff60){if(flush())commit(String.valueOf((char)code));}
    else if(label!=null&&label.length()==1&&flush())commit(label.toString());
    else Bar.toast("請使用上方工具列切換");
  }
  return true;
 }
 static int dp(Context c,int x){return Math.round(c.getResources().getDisplayMetrics().density*x);}
 static TextView button(LinearLayout row,String text,int width,int size,Runnable run){
  TextView t=new TextView(row.getContext());t.setText(text);t.setGravity(Gravity.CENTER);
  t.setTextSize(size);t.setTextColor(0xff102d37);t.setBackgroundColor(0xfff3f7f7);
  t.setOnClickListener(v->run.run());t.setSingleLine();
  row.addView(t,new LinearLayout.LayoutParams(width==0?0:dp(row.getContext(),width),-1,width==0?1:0));
  return t;
 }
 static void render(Bar b){
  if(input.isEmpty()){
   if(!b.zh){button(b,"詞典",48,14,Local::dictionary);button(b,"切換",48,14,Bar::picker);return;}
   button(b,"切換",0,15,Bar::picker);
   button(b,"詞典",0,15,Local::dictionary);
   button(b,"EN",0,15,()->open((View)Bar.view,false,false));
   button(b,"123",0,15,()->open((View)Bar.view,true,false));
   button(b,"收起",0,15,()->Bar.ime.requestHideSelf(0));
   return;
  }
  HorizontalScrollView scroll=new HorizontalScrollView(b.getContext());
  LinearLayout row=new LinearLayout(b.getContext());
  scroll.addView(row,-2,-1);b.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  String symbols=ZhuyinEngine.symbolsForSingleKey(input);
  for(int i=0;i<symbols.length();i++){String token=symbols.substring(i,i+1);button(row,token,40,21,()->select(token,1)).setTextColor(0xff00735b);}
  if(engine==null)button(row,"載入中",80,15,()->{});
  int pos=0;
  for(ZhuyinEngine.Choice c:choices){
   TextView t=button(row,c.word(),Math.max(42,16+c.word().length()*23),20,()->select(c.word(),c.consumed()));
   if(pos++==0)t.setBackgroundColor(0xffc6e4dc);
   t.setContentDescription(c.word()+" "+ZhuyinEngine.displayReading(c.reading()));
  }
  String locked=Reading.locked(input);
  if(choices.isEmpty()&&engine!=null&&symbols.isEmpty()){
   if(locked.isEmpty())button(row,"請退格",78,14,Local::delete);
   else button(row,"無符合字，請改聲調",148,14,Local::unlock);
  }
  if(!locked.isEmpty()){
   int end=Reading.end(input,Reading.start(input));
   char mark=input.charAt(end);
   String label=locked+(ZhuyinEngine.TONES.indexOf(mark)<0?"":String.valueOf(mark));
   TextView tag=button(b,label+" ↶",Math.max(61,19+label.length()*15),14,Local::unlock);
   tag.setTextColor(0xff006855);tag.setBackgroundColor(0xffdeeee9);
   tag.setContentDescription(label+"，重選讀音");
   return;
  }
  button(b,"聲調",52,14,()->{
   b.removeAllViews();
   for(int i=0;i<5;i++){String t=ZhuyinEngine.TONES.substring(i,i+1);
    button(b,t,0,24,()->setTone(t.charAt(0)));
   }
   button(b,"返回",0,14,Local::update);
  });
 }
 static void open(View anchor,boolean num,boolean upper){
  if(anchor==null||anchor.getWindowToken()==null||anchor.getWidth()==0||!flush())return;
  dismiss();
  LinearLayout body=new LinearLayout(anchor.getContext());body.setOrientation(LinearLayout.VERTICAL);body.setBackgroundColor(0xffbcc6c9);
  String[] rows=num?new String[]{"123⌫","456+","789/","-0.↵"}:new String[]{"qwertyuiop","asdfghjkl","⇧zxcvbnm⌫"};
  for(String letters:rows){
   LinearLayout row=new LinearLayout(body.getContext());body.addView(row,new LinearLayout.LayoutParams(-1,0,1));
   for(int j=0;j<letters.length();j++){
    String s=letters.substring(j,j+1);String t=upper?s.toUpperCase(Locale.ROOT):s;
    TextView key=button(row,t,0,20,()->{
     if(t.equals("⌫"))delete();else if(t.equals("↵"))enter();
     else if(t.equals("⇧"))open(anchor,false,!upper);
     else{commit(t);if(upper)open(anchor,false,false);}
    });
    ((LinearLayout.LayoutParams)key.getLayoutParams()).setMargins(1,1,1,1);
   }
  }
  LinearLayout bottom=new LinearLayout(body.getContext());body.addView(bottom,new LinearLayout.LayoutParams(-1,0,1));
  button(bottom,"返回",0,15,Local::dismiss);
  button(bottom,num?"EN":"123",0,16,()->open(anchor,!num,false));
  button(bottom,"空白",0,16,()->commit(" "));
  button(bottom,".",0,19,()->commit("."));
  button(bottom,"@",0,18,()->commit("@"));
  button(bottom,"↵",0,19,Local::enter);
  panel=new PopupWindow(body,anchor.getWidth(),anchor.getHeight(),false);
  panel.setBackgroundDrawable(new ColorDrawable(0xffebefef));
  panel.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
  panel.setOutsideTouchable(true);
  try{panel.showAsDropDown(anchor,0,-anchor.getHeight(),Gravity.START);}catch(WindowManager.BadTokenException e){dismiss();}
 }
}
