package tw.nine;

import android.content.Context;
import android.os.Handler;
import android.text.InputType;
import android.view.inputmethod.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class Suggestions {
 private static volatile NextWords chinese;
 private static volatile Spell english;
 private static final ExecutorService worker=Executors.newSingleThreadExecutor();
 private static final WordBuffer en=new WordBuffer();
 private static Handler main;
 private static InputConnection owner;
 private static int cursor=-1;
 private static String context="";
 private static int revision;
 private static volatile int job;
 private static List<String> shown=Collections.emptyList();
 private static int green;
 static void load(Context c){
  if(main!=null)return;
  Context app=c.getApplicationContext();
  main=new Handler(app.getMainLooper());
  worker.execute(()->{
   try{DictionaryStore.get(app);main.post(Suggestions::dictionaryChanged);}
   catch(IOException|RuntimeException ignored){}
   try{
    chinese=new NextWords(new InputStreamReader(app.getAssets().open("next16.tsv"),"UTF-8"));
    main.post(()->{if(!context.isEmpty()&&valid()&&Local.input.isEmpty()){predict();Bar.refresh();}});
   }catch(IOException|RuntimeException ignored){}
   try{
    english=new Spell(new InputStreamReader(app.getAssets().open("english16.tsv"),"UTF-8"));
    main.post(()->{if(!en.text.isEmpty()&&valid())lookup();});
   }catch(IOException|RuntimeException ignored){}
  });
 }
 static boolean allowed(int type,int options){
  int v=type&InputType.TYPE_MASK_VARIATION;
  return Learning.allowed(type,options)&&v!=InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
   &&v!=InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS&&v!=InputType.TYPE_TEXT_VARIATION_URI
   &&v!=InputType.TYPE_TEXT_VARIATION_FILTER;
 }
 private static boolean permitted(){
  if(!Local.enabled||Bar.ime==null)return false;
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  return e!=null&&allowed(e.inputType,e.imeOptions);
 }
 private static boolean literalAllowed(){
  if(!Local.enabled||Bar.ime==null||Local.mode==PanelMode.ZHUYIN)return false;
  EditorInfo e=Bar.ime.getCurrentInputEditorInfo();
  return e!=null&&LatinTerms.allowed(e.inputType,e.imeOptions);
 }
 private static boolean valid(){
  return owner!=null&&owner==Local.ic()&&(en.text.isEmpty()?permitted():literalAllowed());
 }
 static void clear(boolean refresh){
  boolean had=!shown.isEmpty();
  if(en.owner!=null)en.finish(Local.ic());
  owner=null;context="";cursor=-1;revision++;job++;
  shown=Collections.emptyList();
  if(had&&refresh){CandidatePanel.close();Bar.refresh();}
 }
 static void selection(int from,int to,int start,int end){
  if(owner==null||!Local.input.isEmpty())return;
  if(!valid()){clear(true);return;}
  if(!en.text.isEmpty()){
   // An editor that ends composition owns the text. Never replace it again.
   if(from!=to||start<0||to!=end)clear(true);
   else cursor=to;
  }else if(start<0){
   if(from!=to||(cursor>=0&&cursor!=to))clear(true);else cursor=to;
  }
 }
 static void typing(){
  if(en.owner!=null)clear(false);
  shown=Collections.emptyList();revision++;job++;
 }
 static String prior(){
  return !context.isEmpty()&&valid()?context:"";
 }
 static void resume(String text){
  clear(false);
  if(!text.isEmpty()&&permitted()){owner=Local.ic();context=text;}
 }
 static List<ZhuyinEngine.Choice> rerank(ZhuyinEngine e,String keys,List<ZhuyinEngine.Choice> words,Learning l){
  if(!Pulse.smart||context.isEmpty()||!valid())return words;
  return Learning.contextual(e,keys,words,l,context,
    chinese==null?Collections.emptyList():chinese.suggest(context));
 }
 static void accepted(String word,boolean more){
  if(!permitted()||Local.mode!=PanelMode.ZHUYIN||Local.alpha){clear(false);return;}
  if(owner!=Local.ic())clear(false);
  owner=Local.ic();cursor=-1;revision++;
  context=NextWords.append(context,word);
  if(!more)predict();
 }
 private static void predict(){
  green=0;shown=!Pulse.nextPrediction||chinese==null?Collections.emptyList():chinese.suggest(context);
  revision++;
 }
 static void letter(String ch){
  SelectAll.clear(true);
  if(!literalAllowed()||!LatinTerms.piece(ch)){Local.commit(ch);return;}
  if(owner!=Local.ic()||!context.isEmpty())clear(false);
  if(Voice.ready())Voice.clear();
  owner=Local.ic();cursor=-1;
  if(!en.type(owner,ch)||en.text.isEmpty()){clear(true);return;}
  lookup();
 }
 static boolean erase(){
  if(en.owner==null)return false;
  if(!valid()||!en.erase(Local.ic())){clear(true);return false;}
  if(en.text.isEmpty())clear(true);else {cursor=-1;lookup();}
  return true;
 }
 static void dictionaryChanged(){
  if(!en.text.isEmpty()&&valid())lookup();
 }
 private static void lookup(){
  final String raw=en.text;
  final int ticket=++job;
  revision++;
  shown=LatinTerms.choices(raw,DictionaryStore.literals(),Collections.emptyList());
  green=shown.size()>1?1:0;
  Bar.refresh();
  if(!permitted()||english==null||!Spell.letters(raw))return;
  worker.execute(()->{
   if(ticket!=job)return;
   List<String> choices=english.suggest(raw);
   final int selected=english.highlight(raw,choices);
   main.post(()->{
    if(ticket!=job||!raw.equals(en.text)||!valid())return;
    List<String> merged=LatinTerms.choices(raw,DictionaryStore.literals(),choices);
    if(merged.equals(shown))return;
    green=merged.size()>1&&LatinTerms.contains(DictionaryStore.literals(),merged.get(1))?1:selected;
    shown=merged;revision++;Bar.refresh();
   });
  });
 }
 static void saveTerm(String raw,int token){
  if(token!=job||!valid()||!LatinTerms.term(raw)||!raw.equals(en.text))return;
  if(!en.matches(owner,raw)){clear(true);return;}
  PersonalDictionary.Entry entry=PersonalDictionary.entry(raw,"");
  clear(true);
  QuickAdd.persist(entry);
 }
 static boolean predicting(){return Pulse.nextPrediction&&!context.isEmpty()&&!shown.isEmpty()&&Local.input.isEmpty()&&valid();}
 static List<ZhuyinEngine.Choice> items(){
  List<ZhuyinEngine.Choice> list=new ArrayList<>();
  if(en.text.isEmpty()&&!Pulse.nextPrediction)return list;
  for(String w:shown)list.add(new ZhuyinEngine.Choice(w,"",0));
  return list;
 }
 static int version(){return revision;}
 static void pick(int snapshot,String word){
  if(snapshot!=revision||!valid()||!Local.input.isEmpty()||!shown.contains(word))return;
  InputConnection ic=owner;
  if(!en.text.isEmpty()){
   en.replace(ic,en.text,word);
   clear(true);return;
  }
  if(!predicting())return;
  CandidatePanel.close();
  CharSequence before=ic.getTextBeforeCursor(context.length(),0);
  CharSequence selected=ic.getSelectedText(0);
  if(before==null||!context.contentEquals(before)||(selected!=null&&selected.length()>0)){clear(true);return;}
  QuickAdd.clear(false);
  Correction.clear(false);
  if(ic.commitText(word,1))accepted(word,false);else clear(false);
  Bar.refresh();
 }
 static boolean render(Bar bar){
  if(shown.isEmpty()||!valid())return false;
  final boolean spell=!en.text.isEmpty();
  if(spell!=(Local.mode!=PanelMode.ZHUYIN)||(!spell&&!Pulse.nextPrediction))return false;
  final int snapshot=revision;
  final int token=job;
  final String raw=en.text;
  final boolean offer=spell&&LatinTerms.term(raw)&&!LatinTerms.contains(DictionaryStore.literals(),raw);
  HorizontalScrollView scroll=spell?new TermStrip(bar.getContext(),offer):new HorizontalScrollView(bar.getContext());
  scroll.setHorizontalScrollBarEnabled(false);
  LinearLayout row=new LinearLayout(bar.getContext());
  row.setBackgroundColor(Theme.barDivider(bar.getContext()));
  scroll.addView(row,-2,-1);bar.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  int i=0;
  for(String word:shown){
   int w=spell?42:Math.max(43,19+word.length()*Pulse.candidateSp);
   TextView t=Local.button(row,word,w,spell?Math.max(12,Pulse.candidateSp-3):Math.max(12,Pulse.candidateSp-1),()->pick(snapshot,word));
   t.setTextColor(i++==green?Theme.primaryGreen(bar.getContext()):Theme.candidateInk(bar.getContext()));
   t.setContentDescription((spell?(i==1?"保留原文 ":"選擇詞彙 "):"接續輸入 ")+word);
   if(spell){
    t.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
    t.setHorizontallyScrolling(false);
    t.setEllipsize(null);
   }else t.setAutoSizeTextTypeUniformWithConfiguration(10,Math.max(12,Pulse.candidateSp-1),1,android.util.TypedValue.COMPLEX_UNIT_SP);
   t.setIncludeFontPadding(false);
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)t.getLayoutParams();
   lp.rightMargin=1;t.setLayoutParams(lp);
   if(i==1&&offer){
    TextView plus=Local.button(row,"➕",38,17,()->saveTerm(raw,token));
    plus.setContentDescription("加入個人詞典，"+raw);
    KeyPanel.feedback(plus,Theme.accentBg(bar.getContext()));
   }
  }
  if(spell){
   // The English panel already has ?123 and 中. Digits still need a route back.
   if(Local.mode==PanelMode.DIGITS){
    Local.button(bar,"符號",44,15,Local::symbols).setContentDescription("切換符號鍵盤");
    Local.button(bar,"EN",40,15,Local::language);
   }
  }
  else{
   Local.button(bar,"›",35,27,()->{if(snapshot==revision)CandidatePanel.toggle(bar);}).setContentDescription("展開聯想詞");
   Local.button(bar,"×",32,21,()->{if(snapshot==revision)clear(true);}).setContentDescription("關閉聯想詞");
  }
  return true;
 }
}
