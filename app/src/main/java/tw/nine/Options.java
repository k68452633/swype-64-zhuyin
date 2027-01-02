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
 private static final int SAVE=201,RESTORE=202,FULL_SAVE=203,FULL_RESTORE=204;
 private static final ExecutorService IO=Executors.newSingleThreadExecutor();
 private LinearLayout body;
 private SharedPreferences prefs;
 private Learning history;
 private TextView count,autoCount;
 private ProgressBar capacityBar;
 private Button backup,restore,reset,fullBackup,fullRestore;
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
  String[] current=NumberPhrases.values(this),shortNames=NumberPhrases.aliases(this);
  AlertDialog.Builder builder=new AlertDialog.Builder(this,dark?
   android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
  Context dialogContext=builder.getContext();
  EditText[] fields=new EditText[current.length],aliases=new EditText[current.length];
  ScrollView scroll=new ScrollView(dialogContext);
  LinearLayout list=new LinearLayout(dialogContext);list.setOrientation(LinearLayout.VERTICAL);
  list.setPadding(dp(16),dp(4),dp(16),dp(8));
  list.setFocusableInTouchMode(true);
  scroll.addView(list,-1,-2);
  TextView explanation=new TextView(dialogContext);
  explanation.setText("每鍵可設定完整詞彙及選填縮寫。縮寫只顯示於按鍵上，長按仍輸入完整內容。詞彙留空即取消。");
  explanation.setTextSize(14);explanation.setTextColor(noteColor());
  list.addView(explanation,-1,-2);
  for(int i=0;i<fields.length;i++){
   String key=NumberPhrases.KEYS.substring(i,i+1);
   if(!NumberPhrases.active(key))continue;
   LinearLayout row=new LinearLayout(dialogContext);row.setGravity(android.view.Gravity.CENTER_VERTICAL);
   TextView mark=new TextView(dialogContext);mark.setText(key);mark.setTextSize(20);
   mark.setTextColor(ink());mark.setGravity(android.view.Gravity.CENTER);
   row.addView(mark,new LinearLayout.LayoutParams(dp(42),dp(48)));
   LinearLayout inputs=new LinearLayout(dialogContext);inputs.setOrientation(LinearLayout.VERTICAL);
   row.addView(inputs,new LinearLayout.LayoutParams(0,-2,1));
   EditText field=new EditText(dialogContext);field.setSingleLine(true);
   field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
   field.setTextSize(16);field.setTextColor(ink());field.setHintTextColor(noteColor());
   field.setHint(i==1?"例如 @gmail.com":"未設定");field.setText(current[i]);
   field.setContentDescription("長按 "+key+" 的詞彙");
   field.setId(android.view.View.generateViewId());
   inputs.addView(field,-1,dp(45));
   EditText alias=new EditText(dialogContext);alias.setSingleLine(true);
   alias.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
   alias.setTextSize(14);alias.setTextColor(ink());alias.setHintTextColor(noteColor());
   alias.setHint(i==1?"顯示縮寫，例如 Gmail":"顯示縮寫（選填）");alias.setText(shortNames[i]);
   alias.setContentDescription("按鍵 "+key+" 的顯示縮寫");
   alias.setId(android.view.View.generateViewId());inputs.addView(alias,-1,dp(42));
   fields[i]=field;aliases[i]=alias;list.addView(row,-1,-2);
  }
  AlertDialog dialog=builder.setTitle("數字鍵盤常用詞彙")
   .setView(scroll).setNegativeButton("取消",null)
   .setPositiveButton("儲存",(d,which)->{
    String[] entries=new String[fields.length],names=new String[fields.length];
    for(int i=0;i<entries.length;i++){entries[i]=fields[i]==null?"":fields[i].getText().toString();names[i]=aliases[i]==null?"":aliases[i].getText().toString().trim();}
    NumberPhrases.save(this,entries,names);
    toast("已儲存常用詞彙");
   }).create();
  dialog.show();list.requestFocus();
  if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(
   android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|
   android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 private void emojiPicker(){
  String[] current=EmojiPrefs.values(this);
  AlertDialog.Builder builder=new AlertDialog.Builder(this,dark?
   android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
  Context c=builder.getContext();LinearLayout layout=new LinearLayout(c);layout.setOrientation(LinearLayout.VERTICAL);
  layout.setPadding(dp(16),dp(8),dp(16),dp(8));layout.setFocusableInTouchMode(true);
  TextView help=new TextView(c);help.setText("每格只能放一個 Emoji；四處快捷鍵共用 15 格。");help.setTextSize(14);layout.addView(help,-1,-2);
  Button sortButton=new Button(c);sortButton.setText("拖曳排序");layout.addView(sortButton,-1,-2);
  LinearLayout editGrid=new LinearLayout(c);editGrid.setOrientation(LinearLayout.VERTICAL);layout.addView(editGrid,-1,-2);
  EditText[] fields=new EditText[EmojiPrefs.COUNT];
  for(int r=0;r<EmojiPrefs.ROWS;r++){
   LinearLayout row=new LinearLayout(c);editGrid.addView(row,-1,-2);
   for(int col=0;col<EmojiPrefs.COLS;col++){
    int i=r*EmojiPrefs.COLS+col;EditText field=new EditText(c);field.setSingleLine(true);
    field.setTextSize(26);field.setGravity(android.view.Gravity.CENTER);
    field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    field.setContentDescription("Emoji 第 "+(i+1)+" 格");field.setText(current[i]);field.setSelectAllOnFocus(true);
    row.addView(field,new LinearLayout.LayoutParams(0,dp(60),1));fields[i]=field;
   }
  }
  MarkDrag sort=new MarkDrag(c,java.util.Arrays.asList(current),ordered->{for(int i=0;i<fields.length;i++)fields[i].setText(ordered.get(i));});
  sort.setVisibility(android.view.View.GONE);layout.addView(sort,-1,dp(60*EmojiPrefs.ROWS));
  sortButton.setOnClickListener(v->{
   if(sort.getVisibility()==android.view.View.VISIBLE){
    sort.abort();sort.setVisibility(android.view.View.GONE);editGrid.setVisibility(android.view.View.VISIBLE);
    sortButton.setText("拖曳排序");help.setText("每格只能放一個 Emoji；四處快捷鍵共用 15 格。");return;
   }
   String[] draft=new String[fields.length];
   for(int i=0;i<fields.length;i++){
    draft[i]=fields[i].getText().toString();
    if(!EmojiPrefs.valid(draft[i])){fields[i].setError("請輸入一個 Emoji");fields[i].requestFocus();return;}
   }
   layout.requestFocus();
   android.view.inputmethod.InputMethodManager imm=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
   if(imm!=null)imm.hideSoftInputFromWindow(layout.getWindowToken(),0);
   sort.replaceDraft(java.util.Arrays.asList(draft));editGrid.setVisibility(android.view.View.GONE);sort.setVisibility(android.view.View.VISIBLE);
   sortButton.setText("編輯表情");help.setText("長按拖曳調整順序，按儲存後套用。");
  });
  ScrollView scroll=new ScrollView(c);scroll.setFillViewport(true);scroll.addView(layout,-1,-2);
  AlertDialog dialog=builder.setTitle("編輯常用 Emoji").setView(scroll)
   .setNegativeButton("取消",null).setPositiveButton("儲存",null).setNeutralButton("恢復預設",null).create();
  dialog.show();layout.requestFocus();
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{for(int i=0;i<fields.length;i++)fields[i].setText(EmojiPrefs.DEFAULT[i]);sort.replaceDraft(java.util.Arrays.asList(EmojiPrefs.DEFAULT));});
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String[] values=new String[fields.length];
   for(int i=0;i<fields.length;i++){
    values[i]=fields[i].getText().toString();
    if(!EmojiPrefs.valid(values[i])){fields[i].setError("請輸入一個 Emoji");fields[i].requestFocus();return;}
   }
   if(EmojiPrefs.restore(this,values)){dialog.dismiss();toast("已儲存常用 Emoji");}
   else toast("儲存失敗");
  });
  if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|
   android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 private void marksPicker(){
  AlertDialog.Builder builder=new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
  Context c=builder.getContext();LinearLayout layout=new LinearLayout(c);layout.setOrientation(LinearLayout.VERTICAL);
  layout.setPadding(dp(12),dp(6),dp(12),dp(6));
  TextView help=new TextView(c);help.setText("長按拖曳排序；綠色前四格顯示在注音鍵盤左側。");help.setTextSize(14);layout.addView(help,-1,-2);
  MarkDrag grid=new MarkDrag(c,false);layout.addView(grid,-1,dp(340));
  AlertDialog dialog=builder.setTitle("標點符號排序").setView(layout)
   .setPositiveButton("完成",null).setNeutralButton("恢復預設排序",null).create();
  dialog.show();
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{grid.abort();Marks.reset(c);grid.reload();grid.scrollTo(0,0);});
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
 private void fontPicker(){
  title("個別字體大小");
  String[] names={"候選字","注音組字","標點符號","鍵盤主字"};
  String[] sample={"開心雲朵","ㄅㄆㄇㄈ","，。！？","ABC ㄅ 123"};
  SeekBar[] bars=new SeekBar[names.length];
  for(int i=0;i<names.length;i++){
   final int index=i;
   TextView line=label("",16,ink(),false),preview=label(sample[i],18,green(),false);
   SeekBar bar=new SeekBar(this);bars[i]=bar;bar.setContentDescription(names[i]+"大小");
   bar.setMin(Pulse.FONT_MIN[i]);bar.setMax(Pulse.FONT_MAX[i]);bar.setProgress(prefs.getInt(Pulse.FONT_KEYS[i],Pulse.FONT_DEFAULT[i]));
   SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
    public void onStartTrackingTouch(SeekBar v){}
    public void onStopTrackingTouch(SeekBar v){}
    public void onProgressChanged(SeekBar v,int n,boolean user){
     line.setText(names[index]+"　"+n+(index==3?"%":index==1?" dp":" sp"));
     preview.setTextSize(index==1?android.util.TypedValue.COMPLEX_UNIT_DIP:android.util.TypedValue.COMPLEX_UNIT_SP,index==3?18*n/100f:n);
     if(prefs.getInt(Pulse.FONT_KEYS[index],Pulse.FONT_DEFAULT[index])!=n){
      prefs.edit().putInt(Pulse.FONT_KEYS[index],n).apply();Pulse.load(Options.this);
     }
    }
   };
   bar.setOnSeekBarChangeListener(listener);listener.onProgressChanged(bar,bar.getProgress(),false);
   body.addView(bar,-1,dp(42));
  }
  button(body,"還原預設字體大小",()->{for(int i=0;i<bars.length;i++)bars[i].setProgress(Pulse.FONT_DEFAULT[i]);});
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
  note("調整後自動儲存。選聲調時，按「ABC」可依序切換有候選字的聲調，未組字時切換英文。");
 }
 private void toggle(String text,String key,boolean on){
  Switch s=new Switch(this);s.setText(text);s.setTextSize(16);s.setTextColor(ink());
  s.setMinHeight(dp(46));s.setChecked(on);
  s.setOnCheckedChangeListener((v,state)->{
   if(key.equals("learn"))history.enable(state);
   else prefs.edit().putBoolean(key,state).apply();
   if(key.equals("learn")||key.equals("autoPhrases"))AutoPhrases.resetSession();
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
  catch(android.content.pm.PackageManager.NameNotFoundException missing){version.setText("V33.5");}
  version.setTextSize(12);version.setTextColor(noteColor());
  headings.addView(version,-1,-2);top.addView(headings,new LinearLayout.LayoutParams(0,-2,2));
  button(top,"完成",this::finish);
  title("選字與詞典");
  toggle("選錯字復原","undo",Pulse.undo);
  note("手動選字後 15 秒內點彎箭頭，回到原本的注音與聲調。繼續打字或移動游標後不能復原。");
  toggle("智慧上下文選字","context",Pulse.smart);
  note("依本次輸入中剛選的中文詞調整相符候選字，保留個人詞典優先順序。");
  toggle("智慧聲調容錯","toneTolerance",Pulse.toneTolerance);
  note("最多容許一個聲調輸入錯誤，正確聲調仍優先；容錯候選以 ≈ 標示，必須手動選字，不會自動送出。");
  toggle("下一字詞預測","nextPrediction",Pulse.nextPrediction);
  note("選完中文字後顯示接續詞彙。關閉不影響智慧上下文選字或英文拼字。");
  button(body,"個人詞典　·　管理、匯入與匯出",()->startActivity(new Intent(this,DictionaryActivity.class)));
  title("數字鍵盤");
  button(body,"編輯常用詞彙",this::numberPhrases);
  note("為數字和指定標點設定長按詞彙，例如 @gmail.com，留空則維持原本按鍵。");
  title("標點符號");
  button(body,"標點符號排序",this::marksPicker);
  title("Emoji");
  button(body,"編輯常用 Emoji",this::emojiPicker);
  note("長按注音 ABC、英文逗號、數字或英文符號鍵盤的笑臉，拖曳選擇後放開輸入。");
  title("輸入保護");
  note("未選字時 Enter 變紅，短按無作用，長按清除整串未選注音；已選好的文字不受影響。");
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
  fontPicker();
  tonePicker();
  title("手感與高度");
  slider(3,Pulse.level,new String[]{"關閉","輕","中","強"});
  note("調整即可試震。若沒有反應，請確認系統已開啟觸控震動。");
  slider(45,Math.max(0,Math.min(45,prefs.getInt("height",100)-80)),null);
  title("學習紀錄");
  toggle("依選字習慣調整排序","learn",history.enabled);
  count=note("");
  capacityBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  capacityBar.setMax(Learning.CAP);
  capacityBar.setProgressTintList(android.content.res.ColorStateList.valueOf(green()));
  capacityBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(dark?0xff38443f:0xffdce7e2));
  capacityBar.setContentDescription("學習容量使用率");
  body.addView(capacityBar,-1,dp(10));updateCount();
  note("優先保留常用與指定優先的詞彙；空間不足時先淘汰低頻、較久未使用的紀錄。");
  note("只儲存選字統計與雜湊識別碼。關閉後保留紀錄，暫停學習與個人排序。");
  LinearLayout buttons=new LinearLayout(this);body.addView(buttons,-1,-2);
  backup=button(buttons,"匯出備份",()->choose(SAVE));
  restore=button(buttons,"還原備份",()->choose(RESTORE));
  note("備份不含個人詞典，檔案未加密，請妥善保管。還原會取代目前的學習紀錄。");
  reset=button(body,"清除學習紀錄",()->confirm(null));reset.setTextColor(dark?0xffff8a80:0xff963d36);
  toggle("自動學習連續詞組","autoPhrases",Pulse.autoPhrases);
  autoCount=note("");updateCount();
  note("連續手動選字，重複出現兩次後加入候選排序。最長八字，獨立於個人詞典；停用學習排序時也暫停。詞組及注音僅儲存在本機，完整備份會包含它們。");
  button(body,"清除自動詞組",()->new AlertDialog.Builder(this).setTitle("清除自動詞組？")
   .setMessage("不影響個人詞典及原本的選字排序。").setNegativeButton("取消",null)
   .setPositiveButton("清除",(d,w)->{Correction.clear(false);AutoPhrases.get(this).restore(new AutoPhrases.Data(0,java.util.Collections.emptyMap()));updateCount();}).show());
  title("剪貼簿");
  note("長按工具列貼上按鈕開啟紀錄，再點搜尋可篩選文字。最多保留100筆近期文字、100筆釘選；安全欄位及系統標記敏感的文字不記錄。未被標記的個資仍可能被保存，請手動刪除。");
  title("完整備份與還原");
  LinearLayout all=new LinearLayout(this);body.addView(all,-1,-2);
  fullBackup=button(all,"完整備份",()->choose(FULL_SAVE));
  fullRestore=button(all,"完整還原",()->choose(FULL_RESTORE));
  note("包含個人詞典、學習排序、長按詞彙與縮寫、標點順序、剪貼簿紀錄、自動詞組及所有輸入法設定。還原會取代現有資料（舊版備份缺少的新項目會保留目前資料）。備份檔未加密，請妥善保管。");
 }
 private void updateCount(){
  int used=history.scores.size();
  count.setText(String.format(java.util.Locale.US,"已使用 %,d / %,d 筆（%.1f%%）",used,Learning.CAP,100.0*used/Learning.CAP));
  capacityBar.setProgress(used);
  capacityBar.setContentDescription(count.getText());
  if(autoCount!=null){AutoPhrases a=AutoPhrases.get(this);autoCount.setText("詞組紀錄 "+a.records.size()+" / "+AutoPhrases.CAP+" 筆（已啟用 "+a.active().size()+" 筆）");}
 }
 @Override protected void onResume(){super.onResume();if(count!=null)updateCount();}
 private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
 private void choose(int task){
  if(busy)return;
  boolean saving=task==SAVE||task==FULL_SAVE;
  Intent i=new Intent(saving?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.setType(saving?"application/octet-stream":"*/*");
  if(saving)i.putExtra(Intent.EXTRA_TITLE,(task==FULL_SAVE?"Swype-full-":"Nine-learning-")+System.currentTimeMillis()+(task==FULL_SAVE?".n9backup":".n9learn"));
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
  fullBackup.setEnabled(!b);fullRestore.setEnabled(!b);
 }
 private void fullFile(int task,Uri uri){
  final FullBackup.Data snapshot;
  try{snapshot=task==FULL_SAVE?FullBackup.capture(this):null;}
  catch(IOException|RuntimeException invalid){toast("無法讀取目前的完整資料");return;}
  setBusy(true);
  IO.execute(()->{
   FullBackup.Data loaded=null;String error=null;
   try{
    if(task==FULL_SAVE){
     try(OutputStream dest=getContentResolver().openOutputStream(uri,"wt")){
      if(dest==null)throw new IOException();FullBackup.write(dest,snapshot);
     }
    }else{
     try(InputStream source=getContentResolver().openInputStream(uri)){
      if(source==null)throw new IOException();loaded=FullBackup.read(source);
     }
    }
   }catch(IOException|RuntimeException failure){
    error=task==FULL_SAVE?"無法完整備份，請確認儲存位置":"備份格式錯誤或檔案不完整，原資料未變動";
   }
   final FullBackup.Data result=loaded;final String failure=error;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed())return;
    setBusy(false);
    if(failure!=null)toast(failure);
    else if(task==FULL_SAVE)toast("已完成完整備份");
    else confirmFull(result);
   });
  });
 }
 private void confirmFull(FullBackup.Data data){
  int phrases=0;for(String value:data.phrases)if(!value.isEmpty())phrases++;
  new AlertDialog.Builder(this).setTitle("完整還原？")
   .setMessage("個人詞典 "+data.words.size()+" 筆、學習紀錄 "+data.history.entries.size()+" 筆、長按詞彙 "+phrases+" 組，以及鍵盤設定。"+(data.clips==null?"舊版備份不含剪貼簿，保留目前紀錄。":"剪貼簿 "+data.clips.size()+" 筆。")+(data.auto==null?"舊版備份保留目前的自動詞組與新字級。":"自動詞組 "+data.auto.entries.size()+" 筆。")+"其他備份內容會取代目前資料。")
   .setNegativeButton("取消",null).setPositiveButton("取代並還原",(d,which)->{
    try{
     Correction.clear(false);QuickAdd.clear(false);Suggestions.clear(false);SelectAll.clear(false);
     FullBackup.restore(this,data);Local.personal=null;
     toast("已完整還原");recreate();
    }catch(IOException|RuntimeException failure){
     toast("還原失敗，已嘗試復原原資料，請確認儲存空間");
    }
   }).show();
 }
 @Override protected void onActivityResult(int task,int result,Intent intent){
  super.onActivityResult(task,result,intent);
  if(busy||result!=RESULT_OK||intent==null||(task!=SAVE&&task!=RESTORE&&task!=FULL_SAVE&&task!=FULL_RESTORE))return;
  Uri uri=intent.getData();if(uri==null||!"content".equals(uri.getScheme()))return;
  if(task==FULL_SAVE||task==FULL_RESTORE){fullFile(task,uri);return;}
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
