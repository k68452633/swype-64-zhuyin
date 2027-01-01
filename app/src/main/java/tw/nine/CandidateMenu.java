package tw.nine;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** Long-press menu for candidate words: pin a specific reading or forget one learned ranking. */
final class CandidateMenu {
 private static View active, hiddenBar, hiddenDeck;

 static boolean visible(){return active!=null&&active.getParent()!=null;}

 static void close(){
  View old=active,b=hiddenBar,d=hiddenDeck;
  active=null;hiddenBar=null;hiddenDeck=null;
  if(old!=null&&old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);
  if(b!=null)b.setVisibility(View.VISIBLE);
  if(d!=null)d.setVisibility(View.VISIBLE);
 }

 static void show(ZhuyinEngine.Choice choice,String snapshot){
  if(choice==null||choice.consumed()<=0||snapshot==null||snapshot.length()<choice.consumed())return;
  if(!(Bar.view instanceof View)||Bar.current==null)return;
  Learning learning=Learning.current();
  if(learning==null){
   Learning stored=Bar.ime==null?null:Learning.get(Bar.ime);
   Bar.toast(stored!=null&&!stored.enabled?"已在設定中關閉常用字學習":"此欄位已停用個人化排序");
   return;
  }
  CandidatePanel.close();
  close();
  View anchor=(View)Bar.view;
  if(!(anchor.getParent() instanceof ViewGroup)||anchor.getWidth()<=0||anchor.getHeight()<=0)return;
  Context c=anchor.getContext();
  ViewGroup host=(ViewGroup)anchor.getParent();
  Bar bar=Bar.current;
  int barH=bar.getHeight()>0?bar.getHeight():Local.dp(c,42);
  int h=anchor.getHeight()+barH;

  String prefix=snapshot.substring(0,choice.consumed());
  String prior=Pulse.smart?Suggestions.prior():"";
  String reading=choice.reading();
  String shownReading=ZhuyinEngine.displayReading(reading);
  boolean pinned=learning.isPinned(reading,choice.word());
  boolean learned=learning.hasLearned(prefix,choice.word(),prior);
  boolean personal=Local.engine!=null&&Local.engine.isPersonal(choice);
  boolean automatic=Local.engine!=null&&Local.engine.isAuto(choice);
  boolean dark=Theme.dark(c);

  ScrollView scroll=new ScrollView(c);
  scroll.setFillViewport(true);
  scroll.setClickable(true);
  scroll.setBackgroundColor(Theme.sheetPaper(c));

  LinearLayout body=new LinearLayout(c);
  body.setOrientation(LinearLayout.VERTICAL);
  body.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  int pad=Local.dp(c,14);
  body.setPadding(pad,Local.dp(c,10),pad,Local.dp(c,10));
  scroll.addView(body,new ScrollView.LayoutParams(-1,-2));

  LinearLayout header=new LinearLayout(c);
  header.setOrientation(LinearLayout.HORIZONTAL);
  header.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=new TextView(c);
  title.setText(choice.word()+"　"+shownReading+(choice.corrected?"（聲調容錯）":""));
  title.setTextSize(18);title.setTypeface(Typeface.DEFAULT_BOLD);
  title.setTextColor(Theme.sheetInk(c));
  header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  TextView cancel=new TextView(c);
  cancel.setText("取消");cancel.setTextSize(15);
  cancel.setTextColor(Theme.sheetCloseInk(c));
  cancel.setPadding(Local.dp(c,10),Local.dp(c,6),Local.dp(c,4),Local.dp(c,6));
  cancel.setOnClickListener(v->{close();Bar.refresh();});
  header.addView(cancel,new LinearLayout.LayoutParams(-2,-2));
  body.addView(header,new LinearLayout.LayoutParams(-1,-2));

  if(personal){
   TextView note=new TextView(c);
   note.setText("此詞已在個人詞典中，個人詞典優先於一般排序。");
   note.setTextSize(12);note.setTextColor(Theme.activeTagInk(c));
   note.setPadding(0,Local.dp(c,4),0,Local.dp(c,4));
   body.addView(note,new LinearLayout.LayoutParams(-1,-2));
  }

  String pinTitle=pinned?"取消「"+shownReading+"」優先":"「"+shownReading+"」優先顯示";
  String pinDesc=pinned?"恢復「"+shownReading+"」的預設與一般學習排序":"只調整「"+shownReading+"」的排序，不影響同鍵其他聲調";
  addOption(body,c,pinTitle,pinDesc,true,dark?0xff1e3530:0xffe3f3ee,Theme.activeTagInk(c),()->{
   Correction.clear(false);
   if(pinned){
    learning.unpinReading(reading,choice.word());
    Bar.toast("已取消「"+choice.word()+"」的讀音優先");
   }else{
    learning.pinReading(reading,choice.word());
    Bar.toast("已設為「"+shownReading+"」優先："+choice.word());
   }
   close();
   if(snapshot.equals(Local.input))Local.update();else Bar.refresh();
  });

  String digits=digitsOf(prefix);
  String ctxDesc=prior.isEmpty()?"":"及前文「"+prior+"」";
  String forgetTitle="忘記這個排序";
  String forgetDesc=learned
   ?"移除按鍵組「"+digits+"」"+ctxDesc+"對此詞的學習分數，保留其他紀錄與個人詞典"
   :"此詞目前沒有可清除的按鍵組或上下文學習紀錄";
  addOption(body,c,forgetTitle,forgetDesc,learned||automatic,dark?0xff362222:0xfffbe9e7,dark?0xffff8a80:0xff963d36,()->{
   Correction.clear(false);
   int removed=learning.forget(prefix,choice.word(),prior);
   if(automatic&&AutoPhrases.get(c).forget(new PersonalDictionary.Entry(choice.word(),choice.reading())))removed++;
   Bar.toast(removed>0?"已忘記「"+choice.word()+"」的排序紀錄":"沒有找到相關的學習紀錄");
   close();
   if(snapshot.equals(Local.input))Local.update();else Bar.refresh();
  });

  active=scroll;hiddenBar=bar;hiddenDeck=anchor;
  bar.setVisibility(View.GONE);
  anchor.setVisibility(View.GONE);
  host.addView(scroll,new LinearLayout.LayoutParams(-1,h));
 }

 private static void addOption(LinearLayout parent,Context c,String title,String subtitle,
   boolean enabled,int bgColor,int titleColor,Runnable action){
  LinearLayout card=new LinearLayout(c);
  card.setOrientation(LinearLayout.VERTICAL);
  int padH=Local.dp(c,12),padV=Local.dp(c,9);
  card.setPadding(padH,padV,padH,padV);
  GradientDrawable bg=new GradientDrawable();
  bg.setColor(enabled?bgColor:(Theme.dark(c)?0xff252930:0xfff0f0f0));
  bg.setCornerRadius(Local.dp(c,8));
  card.setBackground(bg);
  TextView t=new TextView(c);
  t.setText(title);t.setTextSize(15);t.setTypeface(Typeface.DEFAULT_BOLD);
  t.setTextColor(enabled?titleColor:Theme.hintInk(c));
  card.addView(t,new LinearLayout.LayoutParams(-1,-2));
  TextView sub=new TextView(c);
  sub.setText(subtitle);sub.setTextSize(12);
  sub.setTextColor(enabled?Theme.sheetInk(c):Theme.hintInk(c));
  sub.setPadding(0,Local.dp(c,2),0,0);
  card.addView(sub,new LinearLayout.LayoutParams(-1,-2));
  card.setEnabled(enabled);
  if(enabled)card.setOnClickListener(v->action.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
  lp.topMargin=Local.dp(c,8);
  parent.addView(card,lp);
 }

 private static String digitsOf(String input){
  StringBuilder sb=new StringBuilder();
  for(int i=0;i<input.length();i++){
   char ch=input.charAt(i);
   if(!Reading.boundary(ch))sb.append(ZhuyinEngine.digitOf(ch));
  }
  return sb.toString();
 }
}
