package tw.nine;

import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Custom ordering for the left-rail punctuation list, editable via long-press. */
final class Marks {
 static final String KEY="marks";
 private static View active, hiddenBar, hiddenDeck;

 static boolean visible(){return active!=null&&active.getParent()!=null;}

 static void close(){
  View old=active,b=hiddenBar,d=hiddenDeck;
  active=null;hiddenBar=null;hiddenDeck=null;
  if(old!=null&&old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);
  if(b!=null)b.setVisibility(View.VISIBLE);
  if(d!=null)d.setVisibility(View.VISIBLE);
 }

 static List<String> defaults(Context c){
  int id=c.getResources().getIdentifier("chinese_symbol","array",c.getPackageName());
  if(id==0)return Collections.emptyList();
  return new ArrayList<>(Arrays.asList(c.getResources().getStringArray(id)));
 }

 static List<String> merge(List<String> base,String saved){
  if(saved==null||saved.isEmpty())return new ArrayList<>(base);
  Set<String> allowed=new LinkedHashSet<>(base);
  LinkedHashSet<String> out=new LinkedHashSet<>();
  for(String s:saved.split("\t"))if(allowed.contains(s))out.add(s);
  out.addAll(allowed);
  return new ArrayList<>(out);
 }

 static String encode(List<String> list){
  StringBuilder sb=new StringBuilder();
  for(int i=0;i<list.size();i++){if(i>0)sb.append('\t');sb.append(list.get(i));}
  return sb.toString();
 }

 static List<String> load(Context c){
  List<String> base=defaults(c);
  SharedPreferences p=c.getSharedPreferences(Pulse.PREF,0);
  return merge(base,p.getString(KEY,""));
 }

 static void save(Context c,List<String> list){
  c.getSharedPreferences(Pulse.PREF,0).edit().putString(KEY,encode(list)).apply();
 }

 static void reset(Context c){
  c.getSharedPreferences(Pulse.PREF,0).edit().remove(KEY).apply();
 }

 static int move(List<String> list,int from,int to){
  if(from<0||from>=list.size())return from;
  to=Math.max(0,Math.min(list.size()-1,to));
  if(from==to)return from;
  String item=list.remove(from);
  list.add(to,item);
  return to;
 }

 static void showMenu(Context ctx,String symbol,Runnable onChanged){
  if(!(Bar.view instanceof View)||Bar.current==null)return;
  CandidatePanel.close();
  CandidateMenu.close();
  close();
  View anchor=(View)Bar.view;
  if(!(anchor.getParent() instanceof ViewGroup)||anchor.getWidth()<=0||anchor.getHeight()<=0)return;
  Context c=anchor.getContext();
  ViewGroup host=(ViewGroup)anchor.getParent();
  Bar bar=Bar.current;
  int barH=bar.getHeight()>0?bar.getHeight():Local.dp(c,42);
  int h=anchor.getHeight()+barH;

  List<String> order=load(c);
  int idx=order.indexOf(symbol);
  if(idx<0)return;
  final int[] pos={idx};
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
  title.setTextSize(17);title.setTypeface(Typeface.DEFAULT_BOLD);
  title.setTextColor(Theme.sheetInk(c));
  header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  TextView done=new TextView(c);
  done.setText("完成");done.setTextSize(15);done.setTypeface(Typeface.DEFAULT_BOLD);
  done.setTextColor(Theme.primaryGreen(c));
  done.setPadding(Local.dp(c,12),Local.dp(c,6),Local.dp(c,4),Local.dp(c,6));
  done.setOnClickListener(v->{close();Bar.refresh();});
  header.addView(done,new LinearLayout.LayoutParams(-2,-2));
  body.addView(header,new LinearLayout.LayoutParams(-1,-2));

  TextView preview=new TextView(c);
  preview.setTextSize(13);preview.setTextColor(Theme.hintInk(c));
  preview.setPadding(0,Local.dp(c,6),0,Local.dp(c,6));
  body.addView(preview,new LinearLayout.LayoutParams(-1,-2));

  LinearLayout strip=new LinearLayout(c);
  strip.setOrientation(LinearLayout.HORIZONTAL);
  body.addView(strip,new LinearLayout.LayoutParams(-1,Local.dp(c,40)));

  LinearLayout row=new LinearLayout(c);
  row.setOrientation(LinearLayout.HORIZONTAL);
  LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,-2);
  rlp.topMargin=Local.dp(c,10);
  body.addView(row,rlp);

  TextView bTop=actionBtn(row,c,"移到最前",dark?0xff1e3530:0xffe3f3ee,Theme.activeTagInk(c));
  TextView bUp=actionBtn(row,c,"上移",dark?0xff262c34:0xffeceff1,Theme.sheetInk(c));
  TextView bDown=actionBtn(row,c,"下移",dark?0xff262c34:0xffeceff1,Theme.sheetInk(c));
  TextView bEnd=actionBtn(row,c,"移到最後",dark?0xff262c34:0xffeceff1,Theme.sheetInk(c));

  LinearLayout resetRow=new LinearLayout(c);
  resetRow.setOrientation(LinearLayout.HORIZONTAL);
  LinearLayout.LayoutParams resetLp=new LinearLayout.LayoutParams(-1,-2);
  resetLp.topMargin=Local.dp(c,10);
  body.addView(resetRow,resetLp);
  TextView bReset=actionBtn(resetRow,c,"恢復預設排序",dark?0xff362222:0xfffbe9e7,dark?0xffff8a80:0xff963d36);

  Runnable refresh=()->{
   int i=pos[0],n=order.size();
   title.setText("標點排序　"+symbol+"（第 "+(i+1)+" / "+n+" 位）");
   StringBuilder first4=new StringBuilder("左欄前 4 個：");
   for(int k=0;k<Math.min(4,n);k++){if(k>0)first4.append("  ");first4.append(order.get(k));}
   preview.setText(first4.toString());
   strip.removeAllViews();
   int lo=Math.max(0,Math.min(i-2,n-5)),hi=Math.min(n,lo+5);
   for(int k=lo;k<hi;k++){
    TextView cell=new TextView(c);
    cell.setText(order.get(k));cell.setGravity(Gravity.CENTER);cell.setTextSize(17);
    boolean sel=k==i;
    cell.setTextColor(sel?0xffffffff:Theme.sheetInk(c));
    GradientDrawable bg=new GradientDrawable();
    bg.setColor(sel?Theme.railSelectedBg(c):(dark?0xff262a30:0xfff2f2f2));
    bg.setCornerRadius(Local.dp(c,6));
    cell.setBackground(bg);
    LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(0,-1,1);
    clp.setMargins(Local.dp(c,2),0,Local.dp(c,2),0);
    strip.addView(cell,clp);
   }
   bTop.setAlpha(i>0?1f:0.4f);bTop.setEnabled(i>0);
   bUp.setAlpha(i>0?1f:0.4f);bUp.setEnabled(i>0);
   bDown.setAlpha(i<n-1?1f:0.4f);bDown.setEnabled(i<n-1);
   bEnd.setAlpha(i<n-1?1f:0.4f);bEnd.setEnabled(i<n-1);
  };

  Runnable apply=()->{
   save(c,order);
   if(onChanged!=null)onChanged.run();
   refresh.run();
  };

  bTop.setOnClickListener(v->{pos[0]=move(order,pos[0],0);apply.run();});
  bUp.setOnClickListener(v->{pos[0]=move(order,pos[0],pos[0]-1);apply.run();});
  bDown.setOnClickListener(v->{pos[0]=move(order,pos[0],pos[0]+1);apply.run();});
  bEnd.setOnClickListener(v->{pos[0]=move(order,pos[0],order.size()-1);apply.run();});
  bReset.setOnClickListener(v->{
   reset(c);
   order.clear();order.addAll(defaults(c));
   pos[0]=Math.max(0,order.indexOf(symbol));
   if(onChanged!=null)onChanged.run();
   refresh.run();
   Bar.toast("已恢復預設標點排序");
  });

  refresh.run();
  active=scroll;hiddenBar=bar;hiddenDeck=anchor;
  bar.setVisibility(View.GONE);
  anchor.setVisibility(View.GONE);
  host.addView(scroll,new LinearLayout.LayoutParams(-1,h));
 }

 private static TextView actionBtn(LinearLayout row,Context c,String text,int bgColor,int ink){
  TextView b=new TextView(c);
  b.setText(text);b.setGravity(Gravity.CENTER);b.setTextSize(14);
  b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(ink);
  b.setMinHeight(Local.dp(c,42));
  GradientDrawable bg=new GradientDrawable();
  bg.setColor(bgColor);bg.setCornerRadius(Local.dp(c,8));
  b.setBackground(bg);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
  lp.setMargins(Local.dp(c,3),0,Local.dp(c,3),0);
  row.addView(b,lp);
  return b;
 }
}
