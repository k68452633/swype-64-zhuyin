package tw.nine;

import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.view.inputmethod.InputConnection;
import android.widget.*;
import android.text.TextUtils;
import java.util.*;

final class ClipboardPanel {
 private static LinearLayout sheet,list;
 private static ScrollView scroll;
 private static View bar,deck;
 private static InputConnection owner;
 private static LinearLayout searchTools,searchKeys,candidateRow;
 private static TextView queryView;
 private static String query="",searchInput="";
 private static int searchMode;
 static boolean visible(){return sheet!=null&&sheet.getParent()!=null;}
 static void close(){
  LinearLayout old=sheet;View b=bar,d=deck;
  sheet=null;list=null;scroll=null;bar=null;deck=null;owner=null;
  searchTools=null;searchKeys=null;candidateRow=null;queryView=null;query="";searchInput="";searchMode=0;
  if(old!=null&&old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);
  if(b!=null)b.setVisibility(View.VISIBLE);
  if(d!=null)d.setVisibility(View.VISIBLE);
 }
 private static boolean allowed(){
  return Local.enabled&&Local.input.isEmpty()&&Bar.ime!=null&&Local.ic()!=null&&ClipboardHistory.allowed(Bar.ime.getCurrentInputEditorInfo());
 }
 private static boolean current(LinearLayout ticket){return sheet==ticket&&visible()&&owner==Local.ic()&&allowed();}
 static boolean open(View button){
  if(button.getParent()!=Bar.current||!allowed()){Bar.toast("此欄位無法開啟剪貼簿紀錄");return true;}
  if(visible())return true;
  if(Bar.current==null||Bar.view==null||!(Bar.view.getParent() instanceof LinearLayout))return true;
  RepeatDelete.cancelAll();KeyPreview.hide();CandidatePanel.close();CandidateMenu.close();Marks.close();
  Context c=Bar.view.getContext();LinearLayout host=(LinearLayout)Bar.view.getParent();
  bar=Bar.current;deck=Bar.view;owner=Local.ic();
  int height=bar.getLayoutParams().height+deck.getLayoutParams().height;
  LinearLayout panel=new LinearLayout(c);panel.setOrientation(LinearLayout.VERTICAL);
  panel.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);panel.setBackgroundColor(Theme.barBg(c));panel.setClickable(true);
  sheet=panel;
  LinearLayout header=new LinearLayout(c);header.setGravity(Gravity.CENTER_VERTICAL);
  ImageButton logo=icon(c,"paste","剪貼簿",Theme.barInk(c),Theme.barBg(c));logo.setClickable(false);logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  header.addView(logo,new LinearLayout.LayoutParams(dp(c,32),-1));
  TextView title=label(c,"剪貼簿",16,Theme.barInk(c));title.setTypeface(Typeface.DEFAULT_BOLD);
  header.addView(title,new LinearLayout.LayoutParams(0,-1,1));
  TextView clear=label(c,"清除未釘選",13,Theme.activeTagInk(c));clear.setGravity(Gravity.CENTER);
  KeyPanel.feedback(clear,Theme.activeTagBg(c));clear.setPadding(dp(c,8),0,dp(c,8),0);
  clear.setOnClickListener(v->{if(current(panel)){if(!ClipboardHistory.clearRecent(c))Bar.toast("無法清除紀錄");refresh();}});
  header.addView(clear,new LinearLayout.LayoutParams(-2,dp(c,32)));
  ImageButton x=icon(c,"clip_close","關閉剪貼簿",Theme.barInk(c),Theme.barBg(c));
  x.setOnClickListener(v->{if(sheet==panel){close();Bar.refresh();}});
  header.addView(x,new LinearLayout.LayoutParams(dp(c,44),-1));
  TextView search=label(c,"搜尋",14,Theme.activeTagInk(c));search.setGravity(Gravity.CENTER);
  KeyPanel.feedback(search,Theme.activeTagBg(c));search.setContentDescription("搜尋剪貼簿");
  search.setOnClickListener(v->{if(current(panel))toggleSearch(panel);});
  header.addView(search,new LinearLayout.LayoutParams(dp(c,49),-1));
  panel.addView(header,new LinearLayout.LayoutParams(-1,dp(c,42)));
  scroll=new ScrollView(c);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(true);
  list=new LinearLayout(c);list.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);lp.setMargins(dp(c,4),dp(c,4),dp(c,4),dp(c,6));
  panel.addView(scroll,lp);
  bar.setVisibility(View.GONE);deck.setVisibility(View.GONE);
  host.addView(panel,new LinearLayout.LayoutParams(-1,height));
  refresh();
  return true;
 }
 // Search has its own small keyboard, not the host app's InputConnection.
 // It never inserts the query into the message or learns it.
 static boolean matches(String value,String q){
  return value.toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT));
 }
 private static void toggleSearch(LinearLayout panel){
  if(searchTools!=null){
   panel.removeView(searchTools);panel.removeView(searchKeys);
   searchTools=null;searchKeys=null;queryView=null;candidateRow=null;searchInput="";
   refresh();return;
  }
  Context c=panel.getContext();searchTools=new LinearLayout(c);
  searchTools.setGravity(Gravity.CENTER_VERTICAL);
  queryView=label(c,"",15,Theme.sheetInk(c));queryView.setSingleLine(true);
  queryView.setEllipsize(TextUtils.TruncateAt.START);queryView.setPadding(dp(c,8),0,dp(c,4),0);
  queryView.setContentDescription("剪貼簿搜尋文字");
  searchTools.addView(queryView,new LinearLayout.LayoutParams(0,-1,1));
  searchKey(searchTools,"清除",()->{query="";searchInput="";updateSearch();});
  searchKey(searchTools,"完成",()->{if(!searchInput.isEmpty())return;toggleSearch(panel);});
  panel.addView(searchTools,1,new LinearLayout.LayoutParams(-1,dp(c,36)));
  searchKeys=new LinearLayout(c);searchKeys.setOrientation(LinearLayout.VERTICAL);
  int total=panel.getLayoutParams().height;
  int keysHeight=Math.min(dp(c,148),Math.max(dp(c,88),total-dp(c,124)));
  panel.addView(searchKeys,new LinearLayout.LayoutParams(-1,keysHeight));
  renderSearchKeys();updateSearch();
 }
 private static void searchKey(LinearLayout row,String word,Runnable run){
  Context c=row.getContext();TextView t=label(c,word,13,Theme.keyInk(c));
  t.setGravity(Gravity.CENTER);t.setSingleLine();t.setContentDescription("搜尋鍵 "+word);
  t.setAutoSizeTextTypeUniformWithConfiguration(8,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  KeyPanel.feedback(t,Theme.sheetPaper(c));row.addView(t,new LinearLayout.LayoutParams(0,-1,1));
  t.setOnClickListener(v->{if(sheet!=null&&current(sheet))run.run();});
 }
 private static void renderSearchKeys(){
  searchKeys.removeAllViews();Context c=searchKeys.getContext();
  if(searchMode==0){
   HorizontalScrollView strip=new HorizontalScrollView(c);strip.setHorizontalScrollBarEnabled(false);
   candidateRow=new LinearLayout(c);strip.addView(candidateRow,-2,-1);
   searchKeys.addView(strip,new LinearLayout.LayoutParams(-1,0,1));
   for(int r=0;r<3;r++){
    LinearLayout row=KeyPanel.row(searchKeys);
    for(int j=1;j<=3;j++){int digit=r*3+j;
     searchKey(row,ZhuyinEngine.GROUPS[digit],()->{if(searchInput.length()<ZhuyinEngine.MAX_INPUT){searchInput+=digit;updateSearch();}});
    }
   }
   LinearLayout row=KeyPanel.row(searchKeys);
   searchKey(row,"ABC",()->{searchInput="";searchMode=1;renderSearchKeys();updateSearch();});
   searchKey(row,ZhuyinEngine.GROUPS[0],()->{if(searchInput.length()<ZhuyinEngine.MAX_INPUT){searchInput+="0";updateSearch();}});
   searchKey(row,"⌫",ClipboardPanel::searchErase);
  }else{
   candidateRow=null;
   String[] rows=searchMode==1?new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"}:new String[]{"1234567890","@._-+/:","?!#&%=,"};
   for(String letters:rows){
    LinearLayout row=KeyPanel.row(searchKeys);
    for(char ch:letters.toCharArray())searchKey(row,String.valueOf(ch),()->appendQuery(String.valueOf(ch)));
   }
   LinearLayout row=KeyPanel.row(searchKeys);
   searchKey(row,"中",()->{searchMode=0;renderSearchKeys();updateSearch();});
   searchKey(row,searchMode==1?"123":"ABC",()->{searchMode=searchMode==1?2:1;renderSearchKeys();updateSearch();});
   searchKey(row,"空白",()->appendQuery(" "));searchKey(row,"⌫",ClipboardPanel::searchErase);
  }
 }
 static boolean hardware(int keyCode,KeyEvent event){
  if(searchTools==null||sheet==null||!current(sheet))return false;
  if(keyCode==KeyEvent.KEYCODE_DEL){searchErase();return true;}
  if(keyCode==KeyEvent.KEYCODE_ENTER){if(searchInput.isEmpty())toggleSearch(sheet);return true;}
  int c=event.getUnicodeChar();
  if(c>0&&!Character.isISOControl(c)){searchInput="";appendQuery(new String(Character.toChars(c)));return true;}
  return false;
 }
 private static void appendQuery(String s){
  if(query.length()+s.length()<=256)query+=s;updateSearch();
 }
 private static void searchErase(){
  if(!searchInput.isEmpty())searchInput=Reading.erase(searchInput);
  else if(!query.isEmpty())query=query.substring(0,query.offsetByCodePoints(query.length(),-1));
  updateSearch();
 }
 private static void updateSearch(){
  if(queryView!=null)queryView.setText(query.isEmpty()&&searchInput.isEmpty()?"輸入關鍵字":query+(searchInput.isEmpty()?"":"  "+searchInput));
  if(candidateRow!=null){
   candidateRow.removeAllViews();
   if(!searchInput.isEmpty()&&Local.engine!=null){
    final String snapshot=searchInput;
    List<ZhuyinEngine.Choice> choices=Local.engine.expandedForPick(snapshot,Local.engine.suggest(snapshot));
    int count=0;
    for(ZhuyinEngine.Choice pick:choices){
     if(count++>=96)break;
     TextView t=label(candidateRow.getContext(),pick.word(),15,Theme.primaryGreen(candidateRow.getContext()));
     t.setPadding(dp(t.getContext(),9),0,dp(t.getContext(),9),0);t.setGravity(Gravity.CENTER);
     candidateRow.addView(t,new LinearLayout.LayoutParams(-2,-1));
     t.setOnClickListener(v->{if(sheet!=null&&current(sheet)&&snapshot.equals(searchInput)&&pick.consumed()>0){
      searchInput=searchInput.substring(pick.consumed());appendQuery(pick.word());
     }});
    }
   }
  }
  if(scroll!=null)scroll.scrollTo(0,0);refresh();
 }
 private static int dp(Context c,int n){return Local.dp(c,n);}
 private static TextView label(Context c,String s,int size,int color){
  TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);return t;
 }
 private static ImageButton icon(Context c,String name,String desc,int color,int bg){
  ImageButton b=new ImageButton(c);b.setImageDrawable(KeyPanel.art(c,"tool_"+name));b.setColorFilter(color);
  b.setContentDescription(desc);b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);KeyPanel.feedback(b,bg);b.setPadding(0,0,0,0);return b;
 }
 static void refresh(){
  if(!visible())return;
  LinearLayout ticket=sheet;Context c=sheet.getContext();int y=scroll.getScrollY();
  list.removeAllViews();
  List<ClipboardHistory.Entry> entries=ClipboardHistory.entries(c);
  entries.sort((a,b)->Boolean.compare(b.pinned,a.pinned));
  if(!query.isEmpty())entries.removeIf(e->!matches(e.text,query));
  int paper=Theme.dark(c)?Theme.sheetPaper(c):0xfff7f7f7;
  list.setBackgroundColor(paper);
  if(entries.isEmpty()){
   TextView empty=label(c,query.isEmpty()?"尚無剪貼簿紀錄":"沒有符合的剪貼簿紀錄",15,Theme.candidateInk(c));empty.setGravity(Gravity.CENTER);
   list.addView(empty,new LinearLayout.LayoutParams(-1,dp(c,90)));return;
  }
  int height=sheet.getLayoutParams().height;
  int rowHeight=Math.max(dp(c,46),(height-dp(c,52))/5);
  if(searchTools!=null)rowHeight=dp(c,46);
  for(ClipboardHistory.Entry e:entries){
   LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setBackgroundColor(paper);
   TextView value=label(c,e.text,15,Theme.sheetInk(c));value.setMaxLines(2);value.setEllipsize(TextUtils.TruncateAt.END);
   value.setPadding(dp(c,12),0,dp(c,4),0);KeyPanel.feedback(value,paper);
   value.setOnClickListener(v->{if(current(ticket)){InputConnection target=owner;close();Paste.insert(target,e.text);Bar.refresh();}});
   row.addView(value,new LinearLayout.LayoutParams(0,-1,1));
   ImageButton pin=icon(c,"clip_pin",e.pinned?"取消釘選":"釘選",e.pinned?Theme.primaryGreen(c):Theme.sheetCloseInk(c),paper);
   pin.setOnClickListener(v->{if(current(ticket)){if(!ClipboardHistory.toggle(c,e.text))Bar.toast("無法釘選（最多100筆釘選）");refresh();}});
   row.addView(pin,new LinearLayout.LayoutParams(dp(c,34),-1));
   ImageButton del=icon(c,"clip_trash","刪除紀錄",Theme.sheetCloseInk(c),paper);
   del.setOnClickListener(v->{if(current(ticket)){if(!ClipboardHistory.delete(c,e.text))Bar.toast("無法刪除紀錄");refresh();}});
   row.addView(del,new LinearLayout.LayoutParams(dp(c,34),-1));
   list.addView(row,new LinearLayout.LayoutParams(-1,rowHeight));
   View divider=new View(c);divider.setBackgroundColor(Theme.sheetLine(c));list.addView(divider,new LinearLayout.LayoutParams(-1,Math.max(1,dp(c,1))));
  }
  ScrollView sc=scroll;sc.post(()->{if(sc==scroll)sc.scrollTo(0,y);});
 }
}
