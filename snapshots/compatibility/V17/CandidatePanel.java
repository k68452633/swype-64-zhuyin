package tw.nine;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

// Include the suggestion bar in the popup, keeping the original editor focused.
final class CandidatePanel {
 static final int COLS=4, LINES=5;
 static final int LINE=0xffcecece, INK=0xff444444, PAPER=0xffffffff;
 private static PopupWindow active;
 static boolean visible(){return active!=null&&active.isShowing();}
 static void close(){
  PopupWindow old=active;active=null;
  if(old!=null)old.dismiss();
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
  if(anchor.getWindowToken()==null||anchor.getWidth()<=0||anchor.getHeight()<=0)return;
  if(Local.engine==null){Bar.toast("詞庫載入中");return;}
  String snapshot=Local.input;
  List<ZhuyinEngine.Choice> items=predicting?Suggestions.items():Local.engine.expandedForPick(snapshot,Local.choices);
  if(items.isEmpty()){Bar.toast("沒有符合的候選字，請更換讀音或退格");return;}
  if(Local.mode!=PanelMode.ZHUYIN)Local.dismiss();else RepeatDelete.cancelAll();
  Context c=anchor.getContext();
  int[] keyPos=new int[2],barPos=new int[2];
  anchor.getLocationOnScreen(keyPos);bar.getLocationOnScreen(barPos);
  int width=anchor.getWidth(),h=height(anchor.getHeight(),keyPos[1]-barPos[1],bar.getHeight());
  int line=Math.max(1,Math.round(c.getResources().getDisplayMetrics().density*.5f));
  int rowHeight=Math.max(Local.dp(c,38),(h+line)/LINES-line);
  LinearLayout sheet=new LinearLayout(c);
  sheet.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  sheet.setOrientation(LinearLayout.HORIZONTAL);sheet.setBackgroundColor(LINE);
  ListView rows=new ListView(c);
  rows.setDivider(new ColorDrawable(LINE));rows.setDividerHeight(line);
  rows.setBackgroundColor(PAPER);rows.setPadding(0,0,0,0);
  rows.setVerticalScrollBarEnabled(true);
  rows.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
  rows.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
  sheet.addView(rows,new LinearLayout.LayoutParams(0,-1,1));
  PopupWindow win=new PopupWindow(sheet,width,h,false);
  rows.setAdapter(new Rows(win,items,snapshot,rowHeight,line));
  TextView closeKey=KeyPanel.label(c,"×",32);
  closeKey.setContentDescription("收合選字清單");
  closeKey.setTextColor(0xff6a6a6a);
  cellBackground(closeKey);
  closeKey.setOnClickListener(v->{if(active==win){close();Bar.refresh();}});
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(side(width,Local.dp(c,46)),-1);
  lp.leftMargin=line;sheet.addView(closeKey,lp);
  win.setBackgroundDrawable(new ColorDrawable(PAPER));
  win.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
  win.setOutsideTouchable(false);win.setAnimationStyle(0);
  win.setOnDismissListener(()->{if(active==win){active=null;Bar.refresh();}});
  active=win;
  try{win.showAsDropDown(anchor,0,-h,Gravity.LEFT);}
  catch(WindowManager.BadTokenException e){close();return;}
  Bar.refresh();
 }
 static void cellBackground(TextView t){
  android.graphics.drawable.StateListDrawable bg=new android.graphics.drawable.StateListDrawable();
  bg.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(0xffd3e9de));
  bg.addState(new int[0],new ColorDrawable(PAPER));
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
 private static final class Rows extends BaseAdapter {
  final PopupWindow win;
  final List<ZhuyinEngine.Choice> items;
  final int[] marks;
  final String snapshot;
  final int ticket=Suggestions.version();
  final int rowHeight,stroke;
  Rows(PopupWindow w,List<ZhuyinEngine.Choice> values,String input,int h,int gap){
   win=w;items=values;marks=breaks(values,COLS);snapshot=input;rowHeight=h;stroke=gap;
  }
  public int getCount(){return marks.length-1;}
  public long getItemId(int row){return marks[row];}
  public Object getItem(int row){return items.subList(marks[row],marks[row+1]);}
  public View getView(int pos,View recycle,ViewGroup parent){
   Context c=parent.getContext();
   LinearLayout line=recycle instanceof LinearLayout?(LinearLayout)recycle:new LinearLayout(c);
   line.setBaselineAligned(false);line.setBackgroundColor(LINE);
   line.setLayoutParams(new AbsListView.LayoutParams(-1,rowHeight));
   int used=0,index=0;
   for(int i=marks[pos];i<marks[pos+1];i++){
    ZhuyinEngine.Choice choice=items.get(i);
    int width=span(choice.word(),COLS);used+=width;
    TextView t=(TextView)line.getChildAt(index++);
    if(t==null){t=KeyPanel.label(c,"",19);cellBackground(t);line.addView(t);}
    t.setText(HanDisplay.format(t,choice.word()));
    t.setMaxLines(choice.word().codePointCount(0,choice.word().length())>12?2:1);
    t.setContentDescription(choice.word()+" "+ZhuyinEngine.displayReading(choice.reading()));
    t.setTextColor(INK);
    int pad=Local.dp(c,2);t.setPadding(pad,0,pad,0);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,width);
    if(used<COLS)lp.rightMargin=stroke;
    t.setLayoutParams(lp);
    t.setOnClickListener(v->{
     if(active!=win||!snapshot.equals(Local.input))return;
     if(choice.consumed()==0)Suggestions.pick(ticket,choice.word());else Local.select(choice);
    });
   }
   if(used<COLS){
    TextView filler=(TextView)line.getChildAt(index++);
    if(filler==null){filler=KeyPanel.label(c,"",19);cellBackground(filler);line.addView(filler);}
    filler.setText("");filler.setContentDescription(null);
    filler.setOnClickListener(null);filler.setClickable(false);
    filler.setLayoutParams(new LinearLayout.LayoutParams(0,-1,COLS-used));
   }
   if(index<line.getChildCount())line.removeViews(index,line.getChildCount()-index);
   line.setWeightSum(COLS);
   return line;
  }
 }
}
