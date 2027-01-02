package tw.nine;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

public final class Options extends Activity {
 private static final int SAVE=201,RESTORE=202;
 private static final ExecutorService IO=Executors.newSingleThreadExecutor();
 private LinearLayout body;
 private SharedPreferences prefs;
 private Learning history;
 private TextView count;
 private Button backup,restore,reset;
 private boolean busy,dark;
 private int ink(){return dark?0xffe4eaef:0xff163933;}
 private int green(){return dark?0xff4dd0a4:0xff116b56;}
 private int noteColor(){return dark?0xff9aa8a5:0xff4d645f;}
 private int pageBg(){return dark?0xff14171c:0xfffafafa;}
 private int btnBg(){return dark?0xff212a2c:0xffe1f1eb;}
 private int btnActiveBg(){return dark?0xff16796a:0xff116b56;}
 private int dp(int v){return Local.dp(this,v);}
 private TextView label(String s,int size,int color,boolean bold){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
  if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
  v.setPadding(0,dp(bold?12:3),0,dp(4));body.addView(v,-1,-2);return v;
 }
 private void title(String s){label(s,18,green(),true);}
 private TextView note(String s){return label(s,14,noteColor(),false);}
 private Button button(LinearLayout parent,String text,Runnable action){
  Button b=new Button(this);b.setAllCaps(false);b.setText(text);b.setTextSize(15);
  b.setTextColor(green());b.setMinWidth(0);b.setMinHeight(dp(45));
  GradientDrawable bg=new GradientDrawable();bg.setColor(btnBg());bg.setCornerRadius(dp(9));
  b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33007661),bg,null));
  b.setOnClickListener(v->action.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(parent==body?-1:0,-2,parent==body?0:1);
  lp.setMargins(dp(2),dp(5),dp(2),dp(3));parent.addView(b,lp);return b;
 }
 private void numberPhrases(){
  String[] current=NumberPhrases.values(this);
  AlertDialog.Builder builder=new AlertDialog.Builder(this,dark?
   android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
  Context dialogContext=builder.getContext();
  EditText[] fields=new EditText[current.length];
  ScrollView scroll=new ScrollView(dialogContext);
  LinearLayout list=new LinearLayout(dialogContext);list.setOrientation(LinearLayout.VERTICAL);
  list.setPadding(dp(16),dp(4),dp(16),dp(8));
  list.setFocusableInTouchMode(true);
  scroll.addView(list,-1,-2);
  TextView explanation=new TextView(dialogContext);
  explanation.setText("留空即取消長按詞彙。短按維持原本的數字或標點。");
  explanation.setTextSize(14);explanation.setTextColor(noteColor());
  list.addView(explanation,-1,-2);
  for(int i=0;i<fields.length;i++){
   String key=NumberPhrases.KEYS.substring(i,i+1);
   LinearLayout row=new LinearLayout(dialogContext);row.setGravity(android.view.Gravity.CENTER_VERTICAL);
   TextView mark=new TextView(dialogContext);mark.setText(key);mark.setTextSize(20);
   mark.setTextColor(ink());mark.setGravity(android.view.Gravity.CENTER);
   row.addView(mark,new LinearLayout.LayoutParams(dp(42),dp(48)));
   EditText field=new EditText(dialogContext);field.setSingleLine(true);
   field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
   field.setTextSize(16);field.setTextColor(ink());field.setHintTextColor(noteColor());
   field.setHint(i==1?"例如 @gmail.com":"未設定");field.setText(current[i]);
   field.setContentDescription("長按 "+key+" 的詞彙");
   field.setId(android.view.View.generateViewId());
   row.addView(field,new LinearLayout.LayoutParams(0,dp(48),1));
   fields[i]=field;list.addView(row,-1,-2);
  }
  AlertDialog dialog=builder.setTitle("數字鍵盤常用詞彙")
   .setView(scroll).setNegativeButton("取消",null)
   .setPositiveButton("儲存",(d,which)->{
    String[] entries=new String[fields.length];
    for(int i=0;i<entries.length;i++)entries[i]=fields[i].getText().toString();
    NumberPhrases.save(this,entries);
    toast("已儲存常用詞彙");
   }).create();
  dialog.show();list.requestFocus();
  if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(
   android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|
   android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 private void cursorPicker(){
  final String title="移動游標時的處理方式";
  label(title,16,ink(),false);
  Button choose=button(body,Pulse.cursorMode.label,()->{});
  TextView detail=note(Pulse.cursorMode.detail);
  CursorMode[] modes=CursorMode.values();
  String[] names=new String[modes.length];
  for(int i=0;i<names.length;i++)names[i]=modes[i].label;
  choose.setOnClickListener(v->new AlertDialog.Builder(this)
   .setTitle(title)
   .setSingleChoiceItems(names,Pulse.cursorMode.ordinal(),(dialog,index)->{
    CursorMode mode=modes[index];
    prefs.edit().putString("cursorMode",mode.name()).apply();
    Pulse.load(this);
    choose.setText(mode.label);
    detail.setText(mode.detail);
    dialog.dismiss();
   }).setNegativeButton("取消",null).show());
 }
 private void themePicker(){
  LinearLayout row=new LinearLayout(this);body.addView(row,-1,-2);
  String[] names={"淺色","深色","跟隨系統"};
  for(int i=0;i<names.length;i++){
   final int mode=i;
   boolean selected=Pulse.theme==mode;
   Button b=button(row,names[i],()->{
    if(Pulse.theme==mode)return;
    prefs.edit().putInt("theme",mode).apply();
    Pulse.load(this);
    recreate();
   });
   if(selected){
    GradientDrawable bg=new GradientDrawable();bg.setColor(btnActiveBg());bg.setCornerRadius(dp(9));
    b.setBackground(bg);b.setTextColor(0xffffffff);
   }
  }
 }
 private void tonePicker(){
  title("聲調符號大小");
  TextView size=label("",16,ink(),false);
  LinearLayout samples=new LinearLayout(this);
  body.addView(samples,-1,dp(54));
  TextView[] preview=new TextView[ZhuyinEngine.TONES.length()];
  for(int i=0;i<preview.length;i++){
   TextView mark=new TextView(this);
   mark.setText(ZhuyinEngine.TONES.substring(i,i+1));
   mark.setGravity(android.view.Gravity.CENTER);
   mark.setTextColor(green());
   mark.setIncludeFontPadding(false);
   mark.setMaxLines(1);
   samples.addView(mark,new LinearLayout.LayoutParams(0,-1,1));
   preview[i]=mark;
  }
  SeekBar bar=new SeekBar(this);
  bar.setContentDescription("聲調符號大小（dp）");
  bar.setMin(Pulse.TONE_MIN);
  bar.setMax(Pulse.TONE_MAX);
  bar.setProgress(Pulse.toneDp);
  SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar v){}
   public void onStopTrackingTouch(SeekBar v){}
   public void onProgressChanged(SeekBar v,int n,boolean user){
    size.setText(n+" dp");
    for(TextView mark:preview)mark.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,n);
    if(n!=Pulse.toneDp){
     Pulse.toneDp=n;
     prefs.edit().putInt("toneDp",n).apply();
    }
   }
  };
  bar.setOnSeekBarChangeListener(listener);
  listener.onProgressChanged(bar,bar.getProgress(),false);
  body.addView(bar,-1,dp(46));
  LinearLayout row=new LinearLayout(this);body.addView(row,-1,-2);
  button(row,"−1 dp",()->bar.incrementProgressBy(-1));
  button(row,"預設 "+Pulse.TONE_DEFAULT,()->bar.setProgress(Pulse.TONE_DEFAULT));
  button(row,"＋1 dp",()->bar.incrementProgressBy(1));
  note("調整後自動儲存。選聲調時，按「中En」可依序切換一聲、二聲、三聲、四聲和輕聲。");
 }
 private void toggle(String text,String key,boolean on){
  Switch s=new Switch(this);s.setText(text);s.setTextSize(16);s.setTextColor(ink());
  s.setMinHeight(dp(46));s.setChecked(on);
  s.setOnCheckedChangeListener((v,state)->{
   if(key.equals("learn"))history.enable(state);
   else prefs.edit().putBoolean(key,state).apply();
   Pulse.load(this);
  });body.addView(s,-1,-2);
 }
 private void slider(int max,int value,String[] names){
  SeekBar bar=new SeekBar(this);bar.setMax(max);bar.setProgress(value);
  boolean vibration=names!=null;
  bar.setContentDescription(vibration?"按鍵震動強度":"鍵盤高度");
  TextView line=label("",16,ink(),false);
  SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar v){}
   public void onProgressChanged(SeekBar v,int n,boolean user){
    line.setText(vibration?"按鍵震動　"+names[n]:"鍵盤高度　"+(80+n)+"%");
    if(user){
     prefs.edit().putInt(vibration?"vibe":"height",vibration?n:n+80).apply();
     Pulse.load(Options.this);
     if(vibration)Pulse.play(v,n);
    }
   }
   public void onStopTrackingTouch(SeekBar v){}
  };
  bar.setOnSeekBarChangeListener(listener);listener.onProgressChanged(bar,value,false);
  body.addView(bar,-1,dp(42));
 }
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  prefs=getSharedPreferences(Pulse.PREF,0);Pulse.load(this);history=Learning.get(this);
  dark=Theme.dark(this);
  ScrollView page=new ScrollView(this);page.setBackgroundColor(pageBg());body=new LinearLayout(this);
  body.setBackgroundColor(pageBg());body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(18),dp(8),dp(18),dp(30));
  page.addView(body,-1,-2);setContentView(page);
  LinearLayout top=new LinearLayout(this);body.addView(top,-1,-2);
  TextView heading=new TextView(this);heading.setText(getApplicationInfo().loadLabel(getPackageManager())+" 設定");heading.setTextSize(19);
  heading.setTextColor(ink());heading.setTypeface(Typeface.DEFAULT_BOLD);
  LinearLayout headings=new LinearLayout(this);headings.setOrientation(LinearLayout.VERTICAL);
  headings.addView(heading,-1,-2);
  TextView version=new TextView(this);
  try{version.setText("V"+getPackageManager().getPackageInfo(getPackageName(),0).versionName);}
  catch(android.content.pm.PackageManager.NameNotFoundException missing){version.setText("V30.5");}
  version.setTextSize(12);version.setTextColor(noteColor());
  headings.addView(version,-1,-2);top.addView(headings,new LinearLayout.LayoutParams(0,-2,2));
  button(top,"完成",this::finish);
  title("選字與詞典");
  toggle("選錯字復原","undo",Pulse.undo);
  note("手動選字後 15 秒內點彎箭頭，回到原本的注音與聲調。繼續打字或移動游標後不能復原。");
  toggle("智慧上下文選字","context",Pulse.smart);
  note("依本次輸入中剛選的中文詞調整相符候選字，保留個人詞典優先順序。");
  toggle("下一字詞預測","nextPrediction",Pulse.nextPrediction);
  note("選完中文字後顯示接續詞彙。關閉不影響智慧上下文選字或英文拼字。");
  button(body,"個人詞典　·　管理、匯入與匯出",()->startActivity(new Intent(this,DictionaryActivity.class)));
  title("數字鍵盤");
  button(body,"編輯常用詞彙",this::numberPhrases);
  note("為數字和指定標點設定長按詞彙，例如 @gmail.com，留空則維持原本按鍵。");
  title("輸入保護");
  toggle("Enter 防誤觸","guardEnter",Pulse.guardEnter);
  note("注音還沒選完時，按 Enter 保留組字，不送出、搜尋或換行。");
  cursorPicker();
  toggle("切換輸入框時取消組字","guardField",Pulse.guardField);
  toggle("收起鍵盤時取消組字","guardHide",Pulse.guardHide);
  toggle("切換 App 時取消組字","guardApp",Pulse.guardApp);
  note("只清除能確認的未選注音，保留選好的字。切換 App 時，系統可能先通知收起鍵盤或離開欄位，建議三項一起開啟。");
  toggle("只在鍵盤預覽注音","keyboardPreview",Pulse.keyboardPreview);
  note("若某些 App 仍會留下注音，可開啟此選項。下次開啟鍵盤時，注音只顯示在候選列左側，點擊別處會跟隨游標，優先於上方的游標設定。");
  title("外觀配色");
  themePicker();
  note("預設淺色沿用原版灰白配色；選深色或跟隨系統後，下次開啟鍵盤立即套用。");
  tonePicker();
  title("手感與高度");
  slider(3,Pulse.level,new String[]{"關閉","輕","中","強"});
  note("調整即可試震。若沒有反應，請確認系統已開啟觸控震動。");
  slider(45,Math.max(0,Math.min(45,prefs.getInt("height",100)-80)),null);
  title("學習紀錄");
  toggle("依選字習慣調整排序","learn",history.enabled);
  count=note("");updateCount();
  note("只儲存選字統計與雜湊識別碼。關閉後保留紀錄，暫停學習與個人排序。");
  LinearLayout buttons=new LinearLayout(this);body.addView(buttons,-1,-2);
  backup=button(buttons,"匯出備份",()->choose(SAVE));
  restore=button(buttons,"還原備份",()->choose(RESTORE));
  note("備份不含個人詞典，檔案未加密，請妥善保管。還原會取代目前的學習紀錄。");
  reset=button(body,"清除學習紀錄",()->confirm(null));reset.setTextColor(dark?0xffff8a80:0xff963d36);
 }
 private void updateCount(){count.setText("目前有 "+history.scores.size()+" 筆排序紀錄，最多保留 "+Learning.CAP+" 筆。");}
 @Override protected void onResume(){super.onResume();if(count!=null)updateCount();}
 private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
 private void choose(int task){
  if(busy)return;
  Intent i=new Intent(task==SAVE?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.setType(task==SAVE?"application/octet-stream":"*/*");
  if(task==SAVE)i.putExtra(Intent.EXTRA_TITLE,"Nine-learning-"+System.currentTimeMillis()+".n9learn");
  try{startActivityForResult(i,task);}
  catch(ActivityNotFoundException ex){toast("找不到系統檔案選擇器");}
 }
 private void confirm(HistoryFile.Data loaded){
  boolean clear=loaded==null;
  new AlertDialog.Builder(this)
   .setTitle(clear?"要清除學習紀錄嗎？":"還原 "+loaded.entries.size()+" 筆紀錄？")
   .setMessage((clear?"將清除":"備份會取代")+"目前 "+history.scores.size()+" 筆排序紀錄。個人詞典和設定不受影響。")
   .setNegativeButton("取消",null)
   .setPositiveButton(clear?"清除":"取代並還原",(d,which)->{
    Correction.clear(false);
    if(clear)history.clear();else history.restore(loaded);
    updateCount();toast(clear?"已清除學習紀錄":"已還原學習紀錄");
   }).show();
 }
 private void setBusy(boolean b){
  busy=b;backup.setEnabled(!b);restore.setEnabled(!b);reset.setEnabled(!b);
 }
 @Override protected void onActivityResult(int task,int result,Intent intent){
  super.onActivityResult(task,result,intent);
  if(busy||result!=RESULT_OK||intent==null||(task!=SAVE&&task!=RESTORE))return;
  Uri uri=intent.getData();if(uri==null||!"content".equals(uri.getScheme()))return;
  HistoryFile.Data snapshot=task==SAVE?new HistoryFile.Data(history):null;
  setBusy(true);
  IO.execute(()->{
   HistoryFile.Data data=null;
   String error=null;
   try{
    if(task==SAVE){
     try(OutputStream dest=getContentResolver().openOutputStream(uri,"wt")){
      if(dest==null)throw new IOException();HistoryFile.write(dest,snapshot);
     }
    }else{
     try(InputStream src=getContentResolver().openInputStream(uri)){
      if(src==null)throw new IOException();data=HistoryFile.read(src);
     }
    }
   }catch(IOException|RuntimeException e){
    error=task==SAVE?"無法匯出，請確認儲存位置":"無法讀取或備份檔不完整，原紀錄未變動";
   }
   final String failure=error;final HistoryFile.Data loaded=data;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed())return;
    setBusy(false);
    if(failure!=null)toast(failure);
    else if(task==SAVE)toast("已備份 "+snapshot.entries.size()+" 筆學習紀錄");
    else confirm(loaded);
   });
  });
 }
}
