package tw.nine;
import android.content.*;
import android.inputmethodservice.InputMethodService;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.util.AttributeSet;
import java.lang.reflect.*;
import java.util.*;
public class Bar extends LinearLayout {
 public static InputMethodService ime;
 static Object view;
 static final String[] groups={"ㄈㄌㄡㄖ","ㄅㄉㄚ","ㄍㄐㄞㄧ","ㄓㄗㄢㄦ","ㄆㄊㄛ","ㄎㄑㄟㄨ","ㄔㄘㄣ","ㄇㄋㄜㄝ","ㄏㄒㄠㄩ","ㄕㄙㄤㄥ"};
 static String shown="";
 static Set<Bar> bars=Collections.newSetFromMap(new WeakHashMap<Bar,Boolean>());
 static ArrayList<String> pending,export;
 static boolean pendingZh;
 public static void start(Object v){view=v;reset();if(ime!=null)Tap.start(ime);}
 public static void reset(){show("");}
 static void show(String s){if(s.equals(shown))return;shown=s; for(Bar b:new ArrayList<>(bars))if(b.symbols)b.render();}
 static Object call(Object o,String name,Object... args)throws Exception{
  Class<?>[] types=new Class[args.length];
  for(int i=0;i<args.length;i++)types[i]=args[i] instanceof Integer?int.class:args[i].getClass();
  return o.getClass().getMethod(name,types).invoke(o,args);
 }
 static Object core(boolean zh)throws Exception{
  Field f=view.getClass().getDeclaredField(zh?"mChineseInput":"mAlphaInput");f.setAccessible(true);return f.get(view);
 }
 static int count()throws Exception{return (Integer)call(core(true),"getKeyCount");}
 public static boolean key(Object v,int code,int[] codes){
  view=v; reset();
  if(code==6998){picker();return true;}
  try{
   if(code>=0x3105&&code<=0x3129&&count()==0){commit(String.valueOf((char)code));return true;}
   if(code>=48&&code<=57&&count()==0&&!(Boolean)call(v,"isSymbolPageShown")){
    final String s=groups[code-48];
    show(s);
   }
  }catch(Exception ignored){}
  return false;
 }
 static void commit(String s)throws Exception{
  InputConnection ic=ime.getCurrentInputConnection();if(ic==null)return;
  if(count()>0)call(view,"clearCurrentActiveWord");
  reset();ic.commitText(s,1);
 }
 public static void picker(){if(ime!=null)((InputMethodManager)ime.getSystemService(Context.INPUT_METHOD_SERVICE)).showInputMethodPicker();}
 boolean zh,symbols;
 public Bar(Context c,AttributeSet a){super(c,a);zh="zh".equals(getTag());symbols="symbols".equals(getTag());bars.add(this);render();}
 protected void onAttachedToWindow(){super.onAttachedToWindow();render();}
 void render(){
  removeAllViews();
  if(!symbols&&Local.enabled){Local.render(this);return;}
  if(symbols){for(int i=0;i<shown.length();i++)button(shown.substring(i,i+1));}
  else if(zh){button("切換輸入法");button("匯入");button("匯出");button("收起");}
  else{button("切換");button("匯入");button("匯出");}
 }
 void button(final String text){
  TextView b=new TextView(getContext());b.setText(text);b.setGravity(Gravity.CENTER);b.setTextColor(0xffffffff);
  b.setTextSize(symbols?20:14);b.setBackgroundColor(symbols?0xff00695c:0xff354854);
  int width=Math.round((symbols?38:44)*getResources().getDisplayMetrics().density);
  addView(b,new LayoutParams(zh?0:width,-1,zh?(text.length()>2?1.7f:1f):0));
  if(text.equals("匯入")){
   if(pending!=null&&pendingZh==zh)b.setText("寫入");
   b.setOnLongClickListener(new OnLongClickListener(){public boolean onLongClick(View v){pending=null;refresh();toast("已取消待匯入資料");return true;}});
  }
  b.setOnClickListener(new OnClickListener(){public void onClick(View ignored){
   try{
    if(symbols){if(count()==1)commit(text);else reset();}
    else if(text.startsWith("切換"))picker();
    else if(text.equals("收起"))ime.requestHideSelf(0);
    else if(text.equals("匯入")&&pending!=null&&zh==pendingZh)applyWords();
    else{
     boolean save=text.equals("匯出");
     if(save)export=snapshot(core(zh),zh);
     ime.startActivity(new Intent(ime,Files.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("zh",zh).putExtra("save",save));
    }
   }catch(Exception e){toast("操作失敗，請先切換到對應語言再試。");}
  }});
 }
 static void refresh(){for(Bar b:new ArrayList<>(bars))if(!b.symbols)b.render();}
 static void toast(String s){Toast.makeText(ime,s,Toast.LENGTH_LONG).show();}
 static ArrayList<String> snapshot(Object c,boolean z)throws Exception{
  ArrayList<String> list=new ArrayList<>();StringBuilder a=new StringBuilder(),b=new StringBuilder();
  int n=z?(Integer)call(c,"udbCount"):100000;
  for(int i=0;i<n;i++){
   if(z){if(!(Boolean)call(c,"udbGetNext",i,a,b))throw new Exception();}
   else if(!(Boolean)call(c,"dlmGetNext",a))break;
   list.add(a.toString()+(z?"\t"+b:""));
  }
  return list;
 }
 void applyWords()throws Exception{
  Object c=core(zh);int ok=0;
  for(String line:pending){
   String[] pair=line.split("\t",-1);
   if((Boolean)(zh?call(c,"udbAdd",pair[0],pair[1]):call(c,"dlmAdd",pair[0])))ok++;
  }
  toast("匯入成功 "+ok+" 筆，未加入 "+(pending.size()-ok)+" 筆");pending=null;refresh();
 }
}
