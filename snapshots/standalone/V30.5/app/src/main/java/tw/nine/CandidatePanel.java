package tw.nine;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

// Render directly inside the IME root view with ScrollView + LinearLayout (no PopupWindow,
// no ListView row-level touch interception). Loads rows in batches for large candidate sets.
final class CandidatePanel {
 static final int COLS=4, LINES=5, BATCH=25;
 static final int LINE=0xffcecece, INK=0xff444444, PAPER=0xffffffff;
 private static View active, hiddenBar, hiddenDeck;
 static boolean visible(){return active!=null&&active.getParent()!=null;}
 static void close(){
  View old=active,b=hiddenBar,d=hiddenDeck;
  active=null;hiddenBar=null;hiddenDeck=null;
  if(old!=null&&old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);
  if(b!=null)b.setVisibility(View.VISIBLE);
  if(d!=null)d.setVisibility(View.VISIBLE);
 }
 static int height(int h,int gap,int barHeight){
  return h+((gap>0&&gap<=barHeight*2)?gap:0);
 }
 static int side(int width,int min){return Math.min(width/4,Math.max(min,Math.round(width*.15f)));}
 static void toggle(Bar bar){
  if(visible()){close();Bar.refresh();return;}
  boolean predicting=Suggestions.predicting();
  if(!(Bar.view instanceof View)||(Local.input.isEmpty()&&!predicting))return;
  View anchor=(View)Bar.view;
  if(!(anchor.getParent() instanceof ViewGroup)||anchor.getWidth()<=0||anchor.getHeight()<=0)return;
  if(Local.engine==null){Bar.toast("詞庫載入中");return;}
  String snapshot=Local.input;
  List<ZhuyinEngine.Choice> items=predicting?Suggestions.items():Local.engine.expandedForPick(snapshot,Local.choices);
  if(items.isEmpty()){Bar.toast("沒有符合的候選字，請更換讀音或退格");return;}
  if(Local.mode!=PanelMode.ZHUYIN)Local.dismiss();else RepeatDelete.cancelAll();
  Context c=anchor.getContext();
  ViewGroup host=(ViewGroup)anchor.getParent();
  int width=anchor.getWidth();
  int barH=bar!=null&&bar.getHeight()>0?bar.getHeight():Local.dp(c,42);
  int h=anchor.getHeight()+barH;
  int line=Math.max(1,Math.round(c.getResources().getDisplayMetrics().density*.5f));
  int rowHeight=Math.max(Local.dp(c,38),(h+line)/LINES-line);
  int lineColor=Theme.sheetLine(c),paperColor=Theme.sheetPaper(c);
  LinearLayout sheet=new LinearLayout(c);
  sheet.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  sheet.setOrientation(LinearLayout.HORIZONTAL);sheet.setBackgroundColor(lineColor);
  sheet.setClickable(true);
  ScrollView scroll=new ScrollView(c);
  scroll.setBackgroundColor(paperColor);
  scroll.setVerticalScrollBarEnabled(true);
  scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
  scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
  scroll.setFillViewport(true);
  LinearLayout list=new LinearLayout(c);
  list.setOrientation(LinearLayout.VERTICAL);
  list.setBackgroundColor(paperColor);
  scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
  int[] marks=breaks(items,COLS);
  int totalRows=marks.length-1;
  int ticket=Suggestions.version();
  int[] loaded={0};
  Runnable loadMore=()->{
   int end=Math.min(totalRows,loaded[0]+BATCH);
   for(int r=loaded[0];r<end;r++){
    list.addView(buildRow(c,sheet,items,marks[r],marks[r+1],snapshot,ticket,rowHeight,line,lineColor,r+1<totalRows));
   }
   loaded[0]=end;
  };
  loadMore.run();
  if(totalRows>BATCH){
   scroll.setOnScrollChangeListener((v,sx,sy,osx,osy)->{
    if(loaded[0]<totalRows&&sy+scroll.getHeight()+rowHeight*3>=list.getHeight())loadMore.run();
   });
  }
  sheet.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
  TextView closeKey=KeyPanel.label(c,"×",32);
  closeKey.setContentDescription("收合選字清單");
  closeKey.setTextColor(Theme.sheetCloseInk(c));
  cellBackground(closeKey);
  closeKey.setOnClickListener(v->{if(active==sheet){close();Bar.refresh();}});
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(side(width,Local.dp(c,46)),-1);
  lp.leftMargin=line;sheet.addView(closeKey,lp);
  active=sheet;hiddenBar=bar;hiddenDeck=anchor;
  if(bar!=null)bar.setVisibility(View.GONE);
  anchor.setVisibility(View.GONE);
  host.addView(sheet,new LinearLayout.LayoutParams(-1,h));
 }
 private static LinearLayout buildRow(Context c,View sheet,List<ZhuyinEngine.Choice> items,int from,int to,
   String snapshot,int ticket,int rowHeight,int stroke,int lineColor,boolean divider){
  LinearLayout row=new LinearLayout(c);
  row.setOrientation(LinearLayout.HORIZONTAL);
  row.setBaselineAligned(false);
  row.setBackgroundColor(lineColor);
  row.setWeightSum(COLS);
  LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,rowHeight);
  if(divider)rlp.bottomMargin=stroke;
  row.setLayoutParams(rlp);
  int used=0,pad=Local.dp(c,2);
  for(int i=from;i<to;i++){
   final ZhuyinEngine.Choice choice=items.get(i);
   int width=span(choice.word(),COLS);used+=width;
   TextView t=KeyPanel.label(c,choice.word(),19);
   cellBackground(t);
   t.setMaxLines(choice.word().codePointCount(0,choice.word().length())>12?2:1);
   t.setContentDescription(choice.word()+" "+ZhuyinEngine.displayReading(choice.reading()));
   t.setTextColor(Theme.sheetInk(c));
   t.setPadding(pad,0,pad,0);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,width);
   if(used<COLS)lp.rightMargin=stroke;
   t.setOnClickListener(v->{
    if(active!=sheet||!snapshot.equals(Local.input))return;
    if(choice.consumed()==0)Suggestions.pick(ticket,choice.word());else Local.select(choice);
   });
   if(choice.consumed()>0){
    t.setOnLongClickListener(v->{
     if(active!=sheet||!snapshot.equals(Local.input))return true;
     CandidateMenu.show(choice,snapshot);return true;
    });
   }
   row.addView(t,lp);
  }
  if(used<COLS){
   View filler=new View(c);
   filler.setBackgroundColor(Theme.sheetPaper(c));
   row.addView(filler,new LinearLayout.LayoutParams(0,-1,COLS-used));
  }
  return row;
 }
 static void cellBackground(TextView t){
  Context c=t.getContext();
  android.graphics.drawable.StateListDrawable bg=new android.graphics.drawable.StateListDrawable();
  bg.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(Theme.sheetPressed(c)));
  bg.addState(new int[0],new ColorDrawable(Theme.sheetPaper(c)));
  t.setBackground(bg);
 }
 static int span(String word,int cols){
  int n=word.codePointCount(0,word.length());
  return Math.min(cols,Math.max(1,(n+2)/3));
 }
 static int[] breaks(List<ZhuyinEngine.Choice> items,int cols){
  int[] marks=new int[items.size()+1];
  int lines=0,used=0;
  for(int i=0;i<items.size();i++){
   int n=span(items.get(i).word(),cols);
   if(used+n>cols){marks[++lines]=i;used=0;}
   used+=n;
  }
  if(used>0)marks[++lines]=items.size();
  return Arrays.copyOf(marks,lines+1);
 }
}
