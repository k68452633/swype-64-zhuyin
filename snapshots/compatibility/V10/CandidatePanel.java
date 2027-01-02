package tw.nine;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

// The editor keeps focus. The toolbar remains above this popup and can close it.
final class CandidatePanel {
 private static PopupWindow active;
 static boolean visible(){return active!=null&&active.isShowing();}
 static void close(){
  PopupWindow old=active;active=null;
  if(old!=null)old.dismiss();
 }
 static void toggle(){
  if(visible()){close();Bar.refresh();return;}
  if(!(Bar.view instanceof View)||Local.input.isEmpty())return;
  View anchor=(View)Bar.view;
  if(anchor.getWindowToken()==null||anchor.getWidth()<=0||anchor.getHeight()<=0)return;
  if(Local.engine==null){Bar.toast("詞庫載入中");return;}
  String snapshot=Local.input;
  List<ZhuyinEngine.Choice> items=Local.engine.expanded(snapshot,Local.choices);
  if(items.isEmpty()){Bar.toast("沒有符合的候選字，請更換讀音或退格");return;}
  Local.dismiss();
  Context c=anchor.getContext();
  ListView rows=new ListView(c);
  rows.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  rows.setDivider(new ColorDrawable(0xffd5dddb));rows.setDividerHeight(1);
  rows.setBackgroundColor(0xffd5dddb);
  rows.setVerticalScrollBarEnabled(true);
  rows.setScrollbarFadingEnabled(false);
  rows.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
  PopupWindow win=new PopupWindow(rows,anchor.getWidth(),anchor.getHeight(),false);
  int cols=Math.max(1,anchor.getWidth()/Math.max(1,Local.dp(c,52)));
  rows.setAdapter(new Rows(win,items,cols,snapshot));
  win.setBackgroundDrawable(new ColorDrawable(0xfff3f7f7));
  win.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
  win.setOutsideTouchable(false);
  win.setOnDismissListener(()->{if(active==win){active=null;Bar.refresh();}});
  active=win;
  try{win.showAsDropDown(anchor,0,-anchor.getHeight(),Gravity.START);}
  catch(WindowManager.BadTokenException e){close();return;}
  Bar.refresh();
 }
 // Group words into variable-width cells without reordering them.
 static int span(String word,int cols){
  int n=word.codePointCount(0,word.length());
  return Math.min(cols,Math.max(1,(n+2)/2));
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
  final int cols;
  final int[] marks;
  final String snapshot;
  Rows(PopupWindow w,List<ZhuyinEngine.Choice> values,int columns,String input){
   win=w;items=values;cols=columns;marks=breaks(values,cols);snapshot=input;
  }
  public int getCount(){return marks.length-1;}
  public long getItemId(int row){return marks[row];}
  public Object getItem(int row){return items.subList(marks[row],marks[row+1]);}
  public View getView(int pos,View recycle,ViewGroup parent){
   Context c=parent.getContext();
   LinearLayout line=recycle instanceof LinearLayout?(LinearLayout)recycle:new LinearLayout(c);
   line.setBaselineAligned(false);
   int used=0,index=0;
   for(int i=marks[pos];i<marks[pos+1];i++){
    ZhuyinEngine.Choice choice=items.get(i);
    int width=span(choice.word(),cols);
    used+=width;
    if(i+1==marks[pos+1]&&pos+1<getCount())width+=cols-used;
    TextView t=(TextView)line.getChildAt(index++);
    if(t==null){
     t=new TextView(c);t.setGravity(Gravity.CENTER);
     t.setMinHeight(Local.dp(c,51));t.setTextSize(20);
     t.setIncludeFontPadding(false);
     line.addView(t);
    }
    t.setText(choice.word());
    boolean symbol=choice.reading().isEmpty();
    t.setContentDescription(symbol?choice.word():choice.word()+" "+ZhuyinEngine.displayReading(choice.reading()));
    t.setTextColor(symbol?0xff00735b:0xff102d37);
    KeyPanel.feedback(t,i==0?0xffc6e4dc:0xfff3f7f7);
    int pad=Local.dp(c,4);t.setPadding(pad,pad,pad,pad);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,width);
    lp.rightMargin=1;t.setLayoutParams(lp);
    t.setOnClickListener(v->{
     if(active!=win||!snapshot.equals(Local.input))return;
     Local.select(choice.word(),choice.consumed());
    });
   }
   if(index<line.getChildCount())line.removeViews(index,line.getChildCount()-index);
   line.setWeightSum(cols);
   return line;
  }
 }
}
