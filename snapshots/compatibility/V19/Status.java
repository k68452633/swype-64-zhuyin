package tw.nine;
import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.io.*;
public final class Status extends Activity {
 LinearLayout page;
 TextView status,info;
 InputMethodManager manager;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String text,int size,int color){
  TextView t=new TextView(this);t.setTextSize(size);t.setTextColor(color);t.setText(text);t.setPadding(0,dp(6),0,dp(6));page.addView(t,-1,-2);return t;
 }
 void button(String s,final int id){
  Button b=new Button(this);b.setText(s);b.setOnClickListener(new View.OnClickListener(){
   public void onClick(View v){
    if(id==1)startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
    if(id==2)manager.showInputMethodPicker();
    if(id==3){manager.hideSoftInputFromWindow(v.getWindowToken(),0);refresh();}
   }
  });page.addView(b,-1,-2);
 }
 public void onCreate(Bundle b){
  super.onCreate(b);
  manager=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
  ScrollView root=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(20),dp(20),dp(20),dp(24));root.addView(page);setContentView(root);
  page.setFocusableInTouchMode(true);page.requestFocus();
  label("Swype 九鍵測試  19",24,0xff134f4d);
  status=label("",16,0xff214f50);
  button("1　開啟輸入法設定",1);button("2　選擇 Swype 九鍵測試",2);
  EditText edit=new EditText(this);edit.setHint("3　點這裡試打「你好」");edit.setSingleLine(true);edit.setSaveEnabled(false);page.addView(edit,-1,dp(62));
  button("重新整理診斷",3);
  CheckBox local=new CheckBox(this);
  local.setText("離線相容組字（新酷音詞庫）");
  local.setChecked(Local.prefersLocal(this));
  page.addView(local,-1,-2);
  label("英文、數字和符號可連續輸入，較長的字串可左右滑動查看。點 ➕ 存入個人詞典，下次輸入開頭兩個字元即可選用。請勿儲存密碼。",14,0xff134f4d);
  label("點上方「貼上」輸入剪貼簿文字。右側「切換」可選擇輸入法。左欄可上下滑動選讀音和聲調。",14,0xff134f4d);
  label("選完「早上」後可點「起床」接著輸入，點 × 回到工具列。英文試打 satarday，點綠色的 Saturday 替換。按空白保留原拼法。",14,0xff134f4d);
  label("逐字選完後，點上方「詞彙 ➕」加入個人詞典，點 × 略過。例如連打 1、9、1、9、1、7，依序選「棒」「棒」「的」，再點「棒棒的 ➕」。",14,0xff134f4d);
  label("請勾選離線相容組字。九鍵可用雙指交替快打，重疊點按依按下順序組字。長按注音鍵，滑到反白的符號後放開。左右滑動鍵盤可移動游標。左欄選音，點右側箭頭展開選字，點右欄 × 收合。英文按 ?123 開啟兩頁符號表，連按 Shift 兩下鎖定大寫。",14,0xff516364);
  label("長按退格可連續刪除。英文輸入時按底列「中En」返回注音，數字模式的「123」維持原畫面。語音結果可左右滑動查看，點文字送出。",14,0xff516364);
  label("常用字會依手動選字次數在本機排序。可到鍵盤「詞典」的「常用字學習」關閉或清除。",14,0xff516364);
  CheckBox simple=new CheckBox(this);
  simple.setVisibility(local.isChecked()?View.GONE:View.VISIBLE);
  local.setOnClickListener(v->{
   try{
    if(local.isChecked()){if(!Local.prefersLocal(this)&&!deleteFile(Local.ORIGINAL))throw new IOException();}
    else openFileOutput(Local.ORIGINAL,0).close();
    simple.setVisibility(local.isChecked()?View.GONE:View.VISIBLE);
    page.requestFocus();manager.hideSoftInputFromWindow(v.getWindowToken(),0);
    Toast.makeText(this,"請重新點選試打欄",Toast.LENGTH_SHORT).show();
   }catch(Exception e){local.setChecked(!local.isChecked());}
  });
  simple.setText("單點相容模式（暫停滑行、長按及按鍵預覽）");
  simple.setChecked(getFileStreamPath(Tap.SIMPLE).exists());
  simple.setOnClickListener(v->{
   boolean enable=((CheckBox)v).isChecked();
   try{
    if(!enable){if(getFileStreamPath(Tap.SIMPLE).exists()&&!deleteFile(Tap.SIMPLE))throw new IOException();}
    else openFileOutput(Tap.SIMPLE,0).close();
    manager.hideSoftInputFromWindow(v.getWindowToken(),0);page.requestFocus();
    Toast.makeText(this,"請重新點選試打欄",Toast.LENGTH_SHORT).show();
   }catch(Exception e){((CheckBox)v).setChecked(!enable);Toast.makeText(this,"無法儲存設定",Toast.LENGTH_SHORT).show();}
  });
  page.addView(simple,-1,-2);
  info=label("",15,0xff27383c);info.setTextIsSelectable(true);
  label("若鍵盤閃退，請按「重新整理診斷」。診斷只留在本機，不記錄試打內容。",14,0xff516364);
 }
 public void onResume(){super.onResume();refresh();}
 int generation;
 void refresh(){
  final int seq=++generation;
  String id=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
  boolean enabled=false;for(InputMethodInfo i:manager.getEnabledInputMethodList())if(getPackageName().equals(i.getPackageName()))enabled=true;
  status.setText(Build.MODEL+"   Android "+Build.VERSION.RELEASE+"\n"+(id!=null&&id.startsWith(getPackageName()+"/")?"目前已選用測試版":enabled?"已啟用，請選擇測試版":"請先啟用測試版"));
  StringBuilder s=new StringBuilder();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(openFileInput("nine-state19"),"UTF-8"))){
   String line;while((line=r.readLine())!=null)s.append(line).append('\n');
  }catch(Exception ignored){}
  if(s.length()==0)s.append("尚無啟動紀錄，請先選用測試版並點試打欄。\n");
  try(BufferedReader r=new BufferedReader(new InputStreamReader(openFileInput("nine-error19"),"UTF-8"))){
   s.append("\n");String line;while((line=r.readLine())!=null)s.append(line).append('\n');
  }catch(Exception ignored){}
  s.append(Local.state()).append("\n");
  info.setText(s.toString());
  if(Build.VERSION.SDK_INT>=31)new Thread(()->{
   String extra=history();
   runOnUiThread(()->{if(seq==generation&&!isFinishing()&&!isDestroyed())info.setText(s.toString()+extra);});
  },"ExitSummary").start();
 }
 @SuppressWarnings("deprecation")
 String history(){
  StringBuilder h=new StringBuilder();
  try{
   ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
   long installed=getPackageManager().getPackageInfo(getPackageName(),0).lastUpdateTime;
   for(ApplicationExitInfo e:am.getHistoricalProcessExitReasons(getPackageName(),0,20)){
    if(!getPackageName().equals(e.getProcessName())||e.getReason()!=ApplicationExitInfo.REASON_CRASH_NATIVE)continue;
    h.append("\n原生崩潰（").append(e.getTimestamp()<installed?"更新前":"本版").append("） ")
      .append(new java.text.SimpleDateFormat("MM/dd HH:mm:ss",java.util.Locale.US).format(new java.util.Date(e.getTimestamp())))
      .append("　訊號 ").append(e.getStatus()).append("\n");
    try(InputStream in=e.getTraceInputStream()){h.append(Trace.parse(in));}
    catch(Exception ex){h.append("無法讀取堆疊");}
    break;
   }
  }catch(Exception ignored){}
  return h.toString();
 }
}
