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
  label("Swype 九鍵測試  03",24,0xff134f4d);
  status=label("",16,0xff214f50);
  button("1　開啟輸入法設定",1);button("2　選擇 Swype 九鍵測試",2);
  EditText edit=new EditText(this);edit.setHint("3　點這裡試打「你好」");edit.setSingleLine(true);edit.setSaveEnabled(false);page.addView(edit,-1,dp(62));
  button("重新整理診斷",3);
  CheckBox simple=new CheckBox(this);
  simple.setText("單點相容模式（暫停滑行、長按及按鍵預覽）");
  simple.setChecked(!getFileStreamPath(Tap.LEGACY).exists());
  simple.setOnClickListener(v->{
   boolean enable=((CheckBox)v).isChecked();
   try{
    if(enable){if(getFileStreamPath(Tap.LEGACY).exists()&&!deleteFile(Tap.LEGACY))throw new IOException();}
    else openFileOutput(Tap.LEGACY,0).close();
    manager.hideSoftInputFromWindow(v.getWindowToken(),0);page.requestFocus();
    Toast.makeText(this,"請重新點選試打欄",Toast.LENGTH_SHORT).show();
   }catch(Exception e){((CheckBox)v).setChecked(!enable);Toast.makeText(this,"無法儲存設定",Toast.LENGTH_SHORT).show();}
  });
  page.addView(simple,-1,-2);
  info=label("",15,0xff27383c);info.setTextIsSelectable(true);
  label("若鍵盤閃退，請按「重新整理診斷」。診斷只留在本機，不記錄試打內容。",14,0xff516364);
 }
 public void onResume(){super.onResume();refresh();}
 void refresh(){
  String id=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
  boolean enabled=false;for(InputMethodInfo i:manager.getEnabledInputMethodList())if(getPackageName().equals(i.getPackageName()))enabled=true;
  status.setText(Build.MODEL+"   Android "+Build.VERSION.RELEASE+"\n"+(id!=null&&id.startsWith(getPackageName()+"/")?"目前已選用測試版":enabled?"已啟用，請選擇測試版":"請先啟用測試版"));
  StringBuilder s=new StringBuilder();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(openFileInput("nine-state3"),"UTF-8"))){
   String line;while((line=r.readLine())!=null)s.append(line).append('\n');
  }catch(Exception ignored){}
  if(s.length()==0)s.append("尚無啟動紀錄，請先選用測試版並點試打欄。\n");
  if(Build.VERSION.SDK_INT>=30)try{
   ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
   java.util.List<?> exits=(java.util.List<?>)ActivityManager.class.getMethod("getHistoricalProcessExitReasons",String.class,int.class,int.class).invoke(am,getPackageName(),0,8);
   for(Object e:exits){
    Class<?> c=e.getClass();
    if(getPackageName().equals(c.getMethod("getProcessName").invoke(e))){
     long time=(Long)c.getMethod("getTimestamp").invoke(e);
     s.append("上次程序結束　").append(new java.text.SimpleDateFormat("MM/dd HH:mm").format(new java.util.Date(time))).append("　代碼 ").append(c.getMethod("getReason").invoke(e));break;
    }
   }
  }catch(Exception ignored){}
  try(BufferedReader r=new BufferedReader(new InputStreamReader(openFileInput("nine-error3"),"UTF-8"))){
   s.append("\n");String line;while((line=r.readLine())!=null)s.append(line).append('\n');
  }catch(Exception ignored){}
  info.setText(s.toString());
 }
}
