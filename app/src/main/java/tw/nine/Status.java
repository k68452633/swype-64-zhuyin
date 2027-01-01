package tw.nine;

import android.app.Activity;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.graphics.Typeface;

public final class Status extends Activity {
 private LinearLayout body;
 private TextView status;
 private InputMethodManager manager;
 private int dp(int x){return Local.dp(this,x);}
 private TextView text(String s,int size,int color){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  t.setPadding(0,dp(6),0,dp(6));body.addView(t,-1,-2);return t;
 }
 private void button(String s,Runnable action){
  Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->action.run());body.addView(b,-1,-2);
 }
 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  manager=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
  ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);
  body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(12),dp(20),dp(22));
  scroll.addView(body,-1,-2);setContentView(scroll);
  String appName=getApplicationInfo().loadLabel(getPackageManager()).toString();
  text(appName,24,0xff15554b).setTypeface(Typeface.DEFAULT_BOLD);
  text(Build.MODEL+"   Android "+Build.VERSION.RELEASE+"   ·   "+(android.os.Process.is64Bit()?"64 位元執行中":"32 位元執行中"),15,0xff41565b);
  status=text("",16,0xff146655);
  button("1　開啟輸入法設定",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
  button("2　選擇 "+appName,()->manager.showInputMethodPicker());
  EditText editor=new EditText(this);editor.setSaveEnabled(false);editor.setHint("3　點這裡試打「你好」");
  editor.setMinLines(2);editor.setMaxLines(4);editor.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
  body.addView(editor,-1,-2);
  button("設定　·　輸入保護、聲調大小與詞典",()->startActivity(new Intent(this,Options.class)));
  text("選錯字時，點選字列左邊的彎箭頭，可回到上一次的注音與聲調。一般退格仍會刪字。",16,0xff15554b);
  text("可在設定中分別匯出個人詞典與學習紀錄。",15,0xff15554b);
  text("按九鍵位置 7、2、8、8 試打「你好」。左欄可上下滑動選讀音、聲調或標點。選聲調時，每按一次「ABC」就換到下一個有效聲調。長按注音滑選單一符號，左右滑動鍵盤移動游標。",15,0xff3e5355);
  text("點 EN 輸入英文，?123 開啟符號。點 ➕ 將選取的詞或整串英數符加入個人詞典。請勿儲存密碼。",15,0xff3e5355);
  text("V33.4　·　個人修改版",14,0xff526264);
  text("組字與拼字在本機完成。麥克風交由手機已安裝的語音服務處理。",14,0xff526264);
 }
 @Override protected void onResume(){
  super.onResume();
  String selected=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
  boolean enabled=false;
  for(InputMethodInfo info:manager.getEnabledInputMethodList())
   if(info.getPackageName().equals(getPackageName()))enabled=true;
  status.setText(selected!=null&&selected.startsWith(getPackageName()+"/")?"目前正使用此版本":enabled?"已啟用，請選擇此版本":"請先啟用此版本");
 }
}
