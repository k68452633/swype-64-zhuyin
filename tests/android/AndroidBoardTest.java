package tw.nine;
import android.app.Activity;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.view.*;
import android.text.InputType;
import android.view.inputmethod.*;
import android.widget.*;
import android.os.*;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk={33,35},qualifiers="zh-rTW-w360dp-h840dp-xxhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class AndroidBoardTest{
 public static class Service extends NineIME {
  EditorInfo info=new EditorInfo();
  InputConnection ic;
  int actions;
  @Override public boolean sendDefaultEditorAction(boolean fromEnter){actions++;return true;}
  public EditorInfo getCurrentInputEditorInfo(){return info;}
  public InputConnection getCurrentInputConnection(){return ic;}
 }
 static int exact(int a){return View.MeasureSpec.makeMeasureSpec(a,View.MeasureSpec.EXACTLY);}
 static void layout(View v){v.measure(exact(1080),View.MeasureSpec.makeMeasureSpec(1800,View.MeasureSpec.AT_MOST));v.layout(0,0,1080,v.getMeasuredHeight());}
 static void tap(View board,int x,int y){
  long time=SystemClock.uptimeMillis();
  for(int a:new int[]{0,1}){
   MotionEvent m=MotionEvent.obtain(time,time+a*30,a,x,y,0);board.dispatchTouchEvent(m);m.recycle();
  }
  shadowOf(Looper.getMainLooper()).idle();
 }
 static void digits(NineBoard b,String keys){
  for(int i=0;i<keys.length();i++){
   int d=keys.charAt(i)-'0',col=d==0?1:(d-1)%3,row=d==0?3:(d-1)/3;
   tap(b,281+259*col,b.getHeight()*(2*row+1)/8);
  }
 }
 static void save(View root,String stage)throws Exception{
  if(!stage.equals("settings"))layout(root);
  android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(root.getWidth(),root.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
  root.draw(new android.graphics.Canvas(b));
  try(FileOutputStream out=new FileOutputStream(stage+Build.VERSION.SDK_INT+".png")){
   b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);
  }
 }
 static void syncIO()throws Exception{
  java.lang.reflect.Field f=Options.class.getDeclaredField("IO");f.setAccessible(true);
  ((java.util.concurrent.ExecutorService)f.get(null)).submit(()->{}).get(4,java.util.concurrent.TimeUnit.SECONDS);
  shadowOf(Looper.getMainLooper()).idle();
 }
 static void findEdits(View view,java.util.List<EditText> fields){
  if(view instanceof EditText)fields.add((EditText)view);
  if(view instanceof ViewGroup){
   ViewGroup group=(ViewGroup)view;
   for(int i=0;i<group.getChildCount();i++)findEdits(group.getChildAt(i),fields);
  }
 }
 static FrameLayout numberButton(LinearLayout panel,String id){
  for(int i=0;i<KeyPanel.NUMBERS.length;i++)for(int j=0;j<KeyPanel.NUMBERS[i].length;j++)
   if(KeyPanel.NUMBERS[i][j].equals(id))return (FrameLayout)((LinearLayout)panel.getChildAt(i)).getChildAt(j);
  throw new AssertionError(id);
 }
 static void numberShortcuts(Service s,EditText editor,LinearLayout root,View anchor)throws Exception{
  String original=value(editor);
  LinearLayout panel=Local.panel;
  String[][] expected={{",","1","2","3","delete"},{"-","4","5","6","切換"},{"☺","7","8","9","mic"},{"中","%","0",".","enter"}};
  assertTrue(java.util.Arrays.deepEquals(expected,KeyPanel.NUMBERS));
  assertFalse(NumberPhrases.active("*"));assertFalse(NumberPhrases.active("#"));
  for(String id:new String[]{",","-","%", "."})assertTrue(NumberPhrases.active(id));
  android.content.SharedPreferences legacy=s.getSharedPreferences("nine-number-phrases",0);
  legacy.edit().putString("*","oldStar").putString("alias/*","Star").putString("#","oldHash").putString("alias/#","Hash").putString(".","oldDecimal").commit();
  assertEquals("oldStar",NumberPhrases.value(NumberPhrases.values(s),"%"));
  assertEquals("Star",NumberPhrases.value(NumberPhrases.aliases(s),"%"));
  assertEquals("oldHash",NumberPhrases.value(NumberPhrases.values(s),"-"));
  assertEquals("Hash",NumberPhrases.value(NumberPhrases.aliases(s),"-"));
  assertEquals("oldDecimal",NumberPhrases.value(NumberPhrases.values(s),"."));
  String[] imported=NumberPhrases.values(s),importedAliases=NumberPhrases.aliases(s);
  legacy.edit().clear().commit();
  assertTrue(NumberPhrases.restore(s,imported,importedAliases));
  assertArrayEquals(imported,NumberPhrases.values(s));assertArrayEquals(importedAliases,NumberPhrases.aliases(s));
  legacy.edit().clear().commit();
  System.out.println("V33.5: exact digit arrangement and legacy shortcut/alias restore OK");
  for(int i=0;i<NumberPhrases.KEYS.length();i++){
   if(!NumberPhrases.active(NumberPhrases.KEYS.substring(i,i+1)))continue;
   FrameLayout key=numberButton(panel,NumberPhrases.KEYS.substring(i,i+1));
   assertFalse(key.isLongClickable());assertEquals(1,key.getChildCount());
  }
  String[] words=new String[NumberPhrases.KEYS.length()];
  for(int i=0;i<words.length;i++)words[i]="詞"+i+" 🐉";
  words[1]="@gmail.com";words[2]="很長的常用文字long@example.com";
  String[] names=new String[words.length];java.util.Arrays.fill(names,"");
  names[1]="Gmail";names[2]="長詞";
  NumberPhrases.save(s,words,names);
  s.onStartInputView(s.info,true);layout(root);
  panel=Local.panel;
  assertEquals(PanelMode.DIGITS,Local.mode);
  assertEquals(5,((LinearLayout)panel.getChildAt(3)).getChildCount());
  assertEquals(23f,((LinearLayout.LayoutParams)numberButton(panel,"中").getLayoutParams()).weight,0f);
  for(int i=0;i<words.length;i++){
   String id=NumberPhrases.KEYS.substring(i,i+1);
   if(!NumberPhrases.active(id))continue;
   FrameLayout key=numberButton(panel,id);
   assertTrue(key.isLongClickable());assertEquals(2,key.getChildCount());
   TextView hint=(TextView)key.getChildAt(1);
   assertEquals(names[i].isEmpty()?words[i]:names[i],hint.getText().toString());
   assertEquals(Gravity.TOP|Gravity.CENTER_HORIZONTAL,((FrameLayout.LayoutParams)hint.getLayoutParams()).gravity);
   assertTrue(hint.getWidth()<=key.getWidth());assertTrue(hint.getTextSize()<((TextView)key.getChildAt(0)).getTextSize());
   Suggestions.clear(true);
   editor.setText("name");move(s,editor,4,4,false);
   key.performClick();assertEquals("name"+id,value(editor));
   key.performLongClick();assertEquals("name"+id+words[i],value(editor));
   assertEquals(-1,BaseInputConnection.getComposingSpanStart(editor.getText()));
  }
  // A real hold and release must not also insert the short-tap digit.
  Suggestions.clear(true);
  editor.setText("name");move(s,editor,4,4,false);
  FrameLayout one=numberButton(panel,"1");
  LinearLayout row=(LinearLayout)one.getParent();
  float x=row.getLeft()+one.getLeft()+one.getWidth()/2f,y=row.getTop()+one.getTop()+one.getHeight()/2f;
  long at=SystemClock.uptimeMillis();
  MotionEvent down=MotionEvent.obtain(at,at,MotionEvent.ACTION_DOWN,x,y,0);
  panel.dispatchTouchEvent(down);down.recycle();
  shadowOf(Looper.getMainLooper()).idleFor(ViewConfiguration.getLongPressTimeout()+150,java.util.concurrent.TimeUnit.MILLISECONDS);
  MotionEvent up=MotionEvent.obtain(at,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,x,y,0);
  panel.dispatchTouchEvent(up);up.recycle();shadowOf(Looper.getMainLooper()).idle();
  assertEquals("name@gmail.com",value(editor));
  save(root,"number-phrases");
  // Rebuild on changed setting, reject a stale view and leave an empty key normal.
  words[1]="";NumberPhrases.save(s,words);
  s.onStartInputView(s.info,true);layout(root);
  one.performLongClick();assertEquals("name@gmail.com",value(editor));
  assertFalse(numberButton(Local.panel,"1").isLongClickable());
  assertEquals(1,numberButton(Local.panel,"1").getChildCount());
  java.util.Arrays.fill(words,"");NumberPhrases.save(s,words);
  s.onStartInputView(s.info,true);layout(root);
  Suggestions.clear(true);
  editor.setText(original);move(s,editor,original.length(),original.length(),false);
  System.out.println("V30.4: 14 active shortcut hints, exact short and long presses, real hold release, settings refresh and stale key protection OK");
 }
 static void settings(Options options)throws Exception{
  ViewGroup window=options.findViewById(android.R.id.content);
  LinearLayout panel=(LinearLayout)((ScrollView)window.getChildAt(0)).getChildAt(0);
  panel.measure(exact(1080),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
  panel.layout(0,0,1080,panel.getMeasuredHeight());
  save(panel,"settings");
  assertTrue(Pulse.smart&&Pulse.undo&&Pulse.level==0);
  assertTrue(Pulse.guardEnter&&Pulse.guardField&&Pulse.guardHide&&Pulse.guardApp);
  assertFalse(Pulse.keyboardPreview);
  assertEquals(CursorMode.FOLLOW,Pulse.cursorMode);
  LinearLayout heading=(LinearLayout)((LinearLayout)panel.getChildAt(0)).getChildAt(0);
  assertEquals("V33.5",((TextView)heading.getChildAt(1)).getText().toString());
  assertTrue(((TextView)heading.getChildAt(1)).getTextSize()<((TextView)heading.getChildAt(0)).getTextSize());
  java.lang.reflect.Field countField=Options.class.getDeclaredField("count"),barField=Options.class.getDeclaredField("capacityBar");
  countField.setAccessible(true);barField.setAccessible(true);
  TextView count=(TextView)countField.get(options);ProgressBar bar=(ProgressBar)barField.get(options);
  assertEquals(20000,bar.getMax());
  Learning l=Learning.get(options);HistoryFile.Data saved=new HistoryFile.Data(l);
  java.util.Map<String,Long> old=new java.util.HashMap<>();
  for(int i=0;i<1024;i++)old.put(String.format(java.util.Locale.US,"%048x",i),1L<<48|i+1);
  l.restore(new HistoryFile.Data(1024,old));options.onResume();
  assertEquals("已使用 1,024 / 20,000 筆（5.1%）",count.getText().toString());assertEquals(1024,bar.getProgress());
  l.clear();options.onResume();assertEquals("已使用 0 / 20,000 筆（0.0%）",count.getText().toString());assertEquals(0,bar.getProgress());
  l.restore(saved);options.onResume();
  System.out.println("V32.0: count, percentage and progress refresh from legacy capacity and clear OK");
  assertFalse(Pulse.nextPrediction);
  Switch predict=null;
  for(int j=0;j<panel.getChildCount();j++){
   View v=panel.getChildAt(j);
   if(v instanceof Switch&&"下一字詞預測".contentEquals(((Switch)v).getText()))predict=(Switch)v;
  }
  assertNotNull(predict);assertFalse(predict.isChecked());
  predict.performClick();Pulse.load(options);assertTrue(Pulse.nextPrediction);
  predict.performClick();Pulse.load(options);assertFalse(Pulse.nextPrediction);
  System.out.println("V30.7: version label and prediction switch default/persistence OK");
  Button phraseEditor=null;
  for(int j=0;j<panel.getChildCount();j++){
   View v=panel.getChildAt(j);
   if(v instanceof Button&&"編輯常用詞彙".contentEquals(((Button)v).getText()))phraseEditor=(Button)v;
  }
  assertNotNull(phraseEditor);
  for(String word:NumberPhrases.values(options))assertEquals("",word);
  phraseEditor.performClick();
  android.app.AlertDialog words=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  java.util.ArrayList<EditText> fields=new java.util.ArrayList<>();
  findEdits(words.getWindow().getDecorView(),fields);
  assertEquals(28,fields.size());
  for(int i=0,j=0;i<15;i++){
   String key=NumberPhrases.KEYS.substring(i,i+1);
   if(!NumberPhrases.active(key))continue;
   assertEquals("長按 "+key+" 的詞彙",fields.get(j*2).getContentDescription());
   assertEquals("按鍵 "+key+" 的顯示縮寫",fields.get(j*2+1).getContentDescription());
   fields.get(j*2).setText(i==1?"@gmail.com":"詞"+i);
   fields.get(j*2+1).setText(i==1?"Gmail":"短"+i);j++;
  }
  words.getButton(-1).performClick();shadowOf(Looper.getMainLooper()).idle();
  String[] stored=NumberPhrases.values(options);
  assertEquals("@gmail.com",stored[1]);assertEquals("詞14",stored[14]);assertEquals("Gmail",NumberPhrases.aliases(options)[1]);
  phraseEditor.performClick();
  words=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  fields.clear();findEdits(words.getWindow().getDecorView(),fields);
  assertEquals("@gmail.com",fields.get(2).getText().toString());assertEquals("Gmail",fields.get(3).getText().toString());
  fields.get(2).setText("不儲存");words.getButton(-2).performClick();
  assertEquals("@gmail.com",NumberPhrases.values(options)[1]);
  phraseEditor.performClick();
  words=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  fields.clear();findEdits(words.getWindow().getDecorView(),fields);
  for(EditText field:fields)field.setText("");
  words.getButton(-1).performClick();shadowOf(Looper.getMainLooper()).idle();
  for(String word:NumberPhrases.values(options))assertEquals("",word);
  for(String alias:NumberPhrases.aliases(options))assertEquals("",alias);
  System.out.println("V30.7: 14 active phrase/alias pairs, save, reload, cancel and clear OK");
  Button picker=null;
  for(int j=0;j<panel.getChildCount();j++){
   View v=panel.getChildAt(j);
   if(v instanceof Button&&CursorMode.FOLLOW.label.contentEquals(((Button)v).getText()))picker=(Button)v;
  }
  assertNotNull(picker);
  for(CursorMode m:CursorMode.values()){
   picker.performClick();shadowOf(Looper.getMainLooper()).idle();
   android.app.AlertDialog d=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   ListView list=d.getListView();assertEquals(6,list.getCount());
   assertEquals(Pulse.cursorMode.ordinal(),list.getCheckedItemPosition());
   list.performItemClick(null,m.ordinal(),m.ordinal());shadowOf(Looper.getMainLooper()).idle();
   Pulse.load(options);assertEquals(m,Pulse.cursorMode);assertEquals(m.label,picker.getText().toString());
  }
  System.out.println("V29.5: default, menu selection and persistence OK");
  int guards=0;
  for(int j=0;j<panel.getChildCount();j++){
   View v=panel.getChildAt(j);
   if(v instanceof Switch){
    Switch sw=(Switch)v;String label=sw.getText().toString();
    if(label.contains("取消組字")){
     assertTrue(sw.isChecked());sw.performClick();Pulse.load(options);
     assertFalse(Pulse.guardEnter&&Pulse.guardField&&Pulse.guardHide&&Pulse.guardApp);
     sw.performClick();Pulse.load(options);
     assertTrue(Pulse.guardEnter&&Pulse.guardField&&Pulse.guardHide&&Pulse.guardApp);
     guards++;
    }
   }
  }
  assertEquals(3,guards);
  assertEquals(26,Pulse.toneDp);
  SeekBar size=null;
  for(int j=0;j<panel.getChildCount();j++){
   View v=panel.getChildAt(j);
   if(v instanceof SeekBar&&"聲調符號大小（dp）".equals(v.getContentDescription()))size=(SeekBar)v;
  }
  assertNotNull(size);
  assertEquals(16,size.getMin());assertEquals(36,size.getMax());
  size.setProgress(36);
  Pulse.toneDp=0;Pulse.load(options);assertEquals(36,Pulse.toneDp);
  LinearLayout steps=(LinearLayout)panel.getChildAt(panel.indexOfChild(size)+1);
  steps.getChildAt(0).performClick();assertEquals(35,Pulse.toneDp);
  steps.getChildAt(2).performClick();assertEquals(36,Pulse.toneDp);
  size.setProgress(16);assertEquals(16,Pulse.toneDp);
  steps.getChildAt(1).performClick();Pulse.load(options);assertEquals(26,Pulse.toneDp);
  System.out.println("V29.2: tone size range, step buttons, reset and persistence OK");
  options.getSharedPreferences(Pulse.PREF,0).edit().putInt("vibe",2).apply();
  Pulse.load(options);assertEquals(2,Pulse.level);
  Pulse.play(panel,2);
  options.getSharedPreferences(Pulse.PREF,0).edit().clear().apply();Pulse.load(options);
  Learning history=Learning.get(options);
  history.learn("153","短","很");history.learn("153","短","很");
  assertEquals(2,history.scores.size());
  android.net.Uri uri=android.net.Uri.parse("content://tw.nine.test/learning.n9learn");
  android.content.Intent i=new android.content.Intent().setData(uri);
  ByteArrayOutputStream output=new ByteArrayOutputStream();
  shadowOf(options.getContentResolver()).registerOutputStream(uri,output);
  options.onActivityResult(201,Activity.RESULT_OK,i);
  syncIO();
  assertEquals(2,HistoryFile.read(new ByteArrayInputStream(output.toByteArray())).entries.size());
  history.clear();
  shadowOf(options.getContentResolver()).registerInputStream(uri,new ByteArrayInputStream(output.toByteArray()));
  options.onActivityResult(202,Activity.RESULT_OK,i);
  syncIO();assertEquals(0,history.scores.size());
  android.app.AlertDialog confirm=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  assertNotNull(confirm);confirm.getButton(-1).performClick();shadowOf(Looper.getMainLooper()).idle();
  assertEquals(2,history.scores.size());
  shadowOf(options.getContentResolver()).registerInputStream(uri,new ByteArrayInputStream(new byte[11]));
  options.onActivityResult(202,Activity.RESULT_OK,i);
  syncIO();assertEquals(2,history.scores.size());history.clear();
  System.out.println("History through content URI, confirmation, rejected invalid import and settings OK");
  fullBackupTest(options);
 }
 static void fullBackupTest(Options options)throws Exception{
  FullBackup.Data before=FullBackup.capture(options);
  DictionaryStore store=DictionaryStore.get(options);
  Learning history=Learning.get(options);
  android.content.SharedPreferences prefs=options.getSharedPreferences(Pulse.PREF,0);
  String[] words=new String[NumberPhrases.KEYS.length()],names=new String[words.length];
  java.util.Arrays.fill(words,"");java.util.Arrays.fill(names,"");
  words[1]="@gmail.com";names[1]="Gmail";words[14]="繁體🐉";names[14]="龍";
  NumberPhrases.save(options,words,names);
  store.replaceEntries(java.util.Arrays.asList(PersonalDictionary.entry("棒棒","ㄅㄤˋ ㄅㄤˋ"),PersonalDictionary.entry("test@example.com","")));
  history.enable(true);history.learn("153","短","很");history.enable(false);
  prefs.edit().putInt("height",111).putInt("vibe",2).putInt("theme",1).putInt("toneDp",32)
   .putBoolean("context",false).putBoolean("undo",false).putBoolean("guardEnter",false)
   .putBoolean("guardField",false).putBoolean("guardHide",false).putBoolean("guardApp",false)
   .putBoolean("nextPrediction",true).putBoolean("keyboardPreview",true)
   .putString("cursorMode","SAVE").putString(Marks.KEY,"?\t,").apply();
  assertTrue(ClipboardHistory.record(options,"備份文字\n🐉"));assertTrue(ClipboardHistory.toggle(options,"備份文字\n🐉"));
  FullBackup.Data expected=FullBackup.capture(options);
  android.net.Uri uri=android.net.Uri.parse("content://tw.nine.test/full");
  android.content.Intent intent=new android.content.Intent().setData(uri);
  ByteArrayOutputStream output=new ByteArrayOutputStream();
  shadowOf(options.getContentResolver()).registerOutputStream(uri,output);
  options.onActivityResult(203,Activity.RESULT_OK,intent);syncIO();
  byte[] data=output.toByteArray();assertTrue(data.length>100);
  FullBackup.Data decoded=FullBackup.read(new ByteArrayInputStream(data));
  assertEquals(expected.words,decoded.words);assertEquals(expected.history.entries,decoded.history.entries);
  assertArrayEquals(expected.ints,decoded.ints);assertArrayEquals(expected.flags,decoded.flags);
  assertEquals(expected.clips,decoded.clips);
  assertArrayEquals(words,decoded.phrases);assertArrayEquals(names,decoded.aliases);assertFalse(decoded.learning);
  FullBackup.restore(options,before);
  byte[] broken=data.clone();broken[12]^=1;
  shadowOf(options.getContentResolver()).registerInputStream(uri,new ByteArrayInputStream(broken));
  options.onActivityResult(204,Activity.RESULT_OK,intent);syncIO();
  assertEquals(before.words,store.entries());assertArrayEquals(before.phrases,NumberPhrases.values(options));
  shadowOf(options.getContentResolver()).registerInputStream(uri,new ByteArrayInputStream(data));
  options.onActivityResult(204,Activity.RESULT_OK,intent);syncIO();
  android.app.AlertDialog dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  assertNotNull(dialog);dialog.getButton(-2).performClick();
  assertEquals(before.words,store.entries());assertArrayEquals(before.phrases,NumberPhrases.values(options));
  shadowOf(options.getContentResolver()).registerInputStream(uri,new ByteArrayInputStream(data));
  options.onActivityResult(204,Activity.RESULT_OK,intent);syncIO();
  dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();dialog.getButton(-1).performClick();
  shadowOf(Looper.getMainLooper()).idle();
  FullBackup.Data actual=FullBackup.capture(options);
  assertEquals(expected.words,actual.words);assertEquals(expected.history.entries,actual.history.entries);
  assertEquals(expected.history.sequence,actual.history.sequence);assertEquals(expected.learning,actual.learning);
  assertArrayEquals(expected.ints,actual.ints);assertArrayEquals(expected.flags,actual.flags);
  assertEquals(expected.clips,actual.clips);
  assertEquals(expected.cursor,actual.cursor);assertEquals(expected.marks,actual.marks);
  assertArrayEquals(words,actual.phrases);assertArrayEquals(names,actual.aliases);
  FullBackup.Data legacy=new FullBackup.Data(before.words,before.history,before.learning,before.ints,before.flags,before.cursor,before.marks,before.phrases,before.aliases,null);
  ByteArrayOutputStream legacyOut=new ByteArrayOutputStream();FullBackup.write(legacyOut,legacy);
  FullBackup.Data old=FullBackup.read(new ByteArrayInputStream(legacyOut.toByteArray()));assertNull(old.clips);
  FullBackup.restore(options,old);assertEquals(expected.clips,ClipboardHistory.entries(options));
  FullBackup.restore(options,before);
  System.out.println("V30.7: full backup SAF export, corrupt rejection, cancellation, replace dictionary/history/settings/phrases/aliases/marks and reload OK");
 }
 static void reportComposition(Service s,EditText e){
  int a=BaseInputConnection.getComposingSpanStart(e.getText());
  int b=BaseInputConnection.getComposingSpanEnd(e.getText());
  assertTrue(a>=0&&b>a);
  s.onUpdateSelection(0,0,e.getSelectionStart(),e.getSelectionEnd(),a,b);
 }
 static void begin(Service s,EditText e,String prefix){
  s.info.inputType=InputType.TYPE_CLASS_TEXT;
  s.info.packageName="tw.nine.host";
  e.setText(prefix);e.setSelection(prefix.length());
  s.ic=e.onCreateInputConnection(s.info);
  s.onStartInputView(s.info,false);
 }
 static void holdEnter(NineBoard board){
  int x=1000,y=board.getHeight()*7/8;long at=SystemClock.uptimeMillis();
  MotionEvent down=MotionEvent.obtain(at,at,MotionEvent.ACTION_DOWN,x,y,0);
  board.dispatchTouchEvent(down);down.recycle();
  shadowOf(Looper.getMainLooper()).idleFor(Tap.HOLD+100,java.util.concurrent.TimeUnit.MILLISECONDS);
  MotionEvent up=MotionEvent.obtain(at,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,x,y,0);
  board.dispatchTouchEvent(up);up.recycle();shadowOf(Looper.getMainLooper()).idle();
 }
 static void new308(Service s,EditText e,NineBoard board,LinearLayout root)throws Exception{
  begin(s,e,"已選");int actions=s.actions;
  digits(board,"728886154");reportComposition(s,e);
  View enter=board.getChildAt(board.getChildCount()-1);
  assertEquals("長按清除未選字",enter.getContentDescription());assertTrue(enter.isLongClickable());
  String before=value(e);tap(board,1000,board.getHeight()*7/8);assertEquals(before,value(e));
  assertEquals(actions,s.actions);save(root,"red-enter");
  holdEnter(board);assertEquals("已選",value(e));assertEquals("",Local.input);assertEquals(actions,s.actions);
  assertFalse(enter.isLongClickable());assertEquals("換行",enter.getContentDescription());
  tap(board,1000,board.getHeight()*7/8);assertEquals(++actions,s.actions);
  // Retain already chosen prefix of a partially committed phrase.
  begin(s,e,"前");for(char ch:"72ˇ88ˇ".toCharArray())Local.append(""+ch);
  for(ZhuyinEngine.Choice c:Local.engine.expandedForPick(Local.input,Local.choices))
   if(c.word().equals("你")&&c.consumed()==3){Local.select(c);break;}
  reportComposition(s,e);holdEnter(board);assertEquals("前你",value(e));assertEquals("",Local.input);assertEquals(actions,s.actions);
  // Keyboard-only mode cannot delete committed text, either.
  s.getSharedPreferences(Pulse.PREF,0).edit().putBoolean("keyboardPreview",true).apply();
  begin(s,e,"保留");digits(board,"7288");holdEnter(board);assertEquals("保留",value(e));assertEquals("",Local.input);
  s.getSharedPreferences(Pulse.PREF,0).edit().remove("keyboardPreview").apply();
  begin(s,e,"有二");QuickAdd.record(new ZhuyinEngine.Choice("有","ㄧㄡˇ",1),false,true);
  QuickAdd.record(new ZhuyinEngine.Choice("二","ㄦˋ",1),false,true);Bar.refresh();layout(root);
  assertEquals(2,Bar.current.getChildCount());
  assertTrue(Bar.current.getChildAt(0).getContentDescription().toString().startsWith("加入個人詞典"));
  assertEquals("略過新增詞彙",Bar.current.getChildAt(1).getContentDescription());
  assertTrue(Bar.current.getChildAt(0).getWidth()>Bar.current.getWidth()*0.8);
  save(root,"full-add");Bar.current.getChildAt(1).performClick();assertEquals(6,Bar.current.getChildCount());
  s.onFinishInputView(true);
  System.out.println("V30.8: real Enter long hold, no short or release output, committed prefix, keyboard-only, exclusive QuickAdd and restored toolbar OK");
 }
 static void restrictedEditor(Service s,EditText e,String prefix,int cursor,boolean blind){
  begin(s,e,prefix);e.setSelection(cursor);
  s.ic=new InputConnectionWrapper(s.ic,false){
   @Override public SurroundingText getSurroundingText(int before,int after,int flags){return null;}
   @Override public ExtractedText getExtractedText(ExtractedTextRequest request,int flags){return null;}
   @Override public CharSequence getTextBeforeCursor(int length,int flags){
    if(blind)return null;
    CharSequence v=super.getTextBeforeCursor(length,0);return v==null?null:v.toString();
   }
  };
  s.onStartInputView(s.info,false);
 }
 static void enterGesture(NineBoard board,int move,boolean timer){
  int x=1000,y=board.getHeight()*7/8;long at=SystemClock.uptimeMillis();
  MotionEvent down=MotionEvent.obtain(at,at,MotionEvent.ACTION_DOWN,x,y,0);
  board.dispatchTouchEvent(down);down.recycle();
  if(move!=0){
   MotionEvent drift=MotionEvent.obtain(at,at+20,MotionEvent.ACTION_MOVE,x+move,y,0);
   board.dispatchTouchEvent(drift);drift.recycle();
  }
  if(timer)shadowOf(Looper.getMainLooper()).idleFor(Tap.HOLD+100,java.util.concurrent.TimeUnit.MILLISECONDS);
  MotionEvent up=MotionEvent.obtain(at,Math.max(SystemClock.uptimeMillis(),at+Tap.HOLD+100),MotionEvent.ACTION_UP,x,y,0);
  board.dispatchTouchEvent(up);up.recycle();shadowOf(Looper.getMainLooper()).idle();
 }
 static void new310(Service s,EditText e,NineBoard board){
  int actions=s.actions;
  String prefix="保留前文🐉";
  for(String keys:new String[]{"254021262253","113593999"}){
   restrictedEditor(s,e,prefix,prefix.length(),false);
   digits(board,keys);
   assertTrue(value(e).length()>prefix.length());assertFalse(Local.input.isEmpty());
   assertEquals("長按清除未選字",board.getChildAt(board.getChildCount()-1).getContentDescription());
   String before=value(e);
   tap(board,1000,board.getHeight()*7/8);assertEquals(before,value(e));
   holdEnter(board);assertEquals(prefix,value(e));assertEquals("",Local.input);
  }
  restrictedEditor(s,e,"前文後文",2,true);
  digits(board,"7288");assertEquals("前文ㄋㄧ_ㄏㄠ後文",value(e));
  enterGesture(board,44,true);assertEquals("前文後文",value(e));assertEquals("",Local.input);
  restrictedEditor(s,e,"ㄋㄧ_ㄏㄠ",5,false);
  digits(board,"7288");assertEquals("ㄋㄧ_ㄏㄠㄋㄧ_ㄏㄠ",value(e));
  enterGesture(board,0,false);assertEquals("ㄋㄧ_ㄏㄠ",value(e));assertEquals("",Local.input);
  begin(s,e,"原文");digits(board,"7288");String before=value(e);
  enterGesture(board,-200,true);assertEquals(before,value(e));assertFalse(Local.input.isEmpty());
  e.setText("不可刪除");e.setSelection(0,e.length());holdEnter(board);
  assertEquals("不可刪除",value(e));assertFalse(Local.input.isEmpty());
  s.onFinishInputView(true);
  begin(s,e,"前文");
  s.ic=new InputConnectionWrapper(s.ic,false){
   boolean ignored;
   @Override public boolean setComposingText(CharSequence text,int pos){
    if(text.length()==0&&!ignored){ignored=true;return true;}
    return super.setComposingText(text,pos);
   }
  };
  s.onStartInputView(s.info,false);digits(board,"7288");reportComposition(s,e);
  holdEnter(board);assertEquals("前文",value(e));assertEquals("",Local.input);
  assertEquals(actions,s.actions);s.onFinishInputView(true);
  System.out.println("V31.0: long phrases, restricted InputConnection, no metadata, intra-key drift, delayed timer, preserved neighbors, stale selection and bounded retry OK");
 }
 static void protections(Service s,EditText e,NineBoard board,LinearLayout root)throws Exception{
  int h=board.getHeight();
  begin(s,e,"前文");
  digits(board,"7288");
  assertEquals("前文ㄋㄧ_ㄏㄠ",e.getText().toString());
  reportComposition(s,e);
  int actions=s.actions;
  Object choices=Local.choices;
  tap(board,1000,h*7/8);tap(board,1000,h*7/8);
  assertEquals(actions,s.actions);assertSame(choices,Local.choices);
  assertEquals("7288",Local.input);
  assertEquals("前文ㄋㄧ_ㄏㄠ",e.getText().toString());
  s.onFinishInputView(true);s.onFinishInput();
  assertEquals("前文",e.getText().toString());assertEquals("",Local.input);
  begin(s,e,"保留");
  for(char ch:"72ˇ88ˇ".toCharArray())Local.append(""+ch);
  ZhuyinEngine.Choice part=null;
  for(ZhuyinEngine.Choice c:Local.engine.expandedForPick(Local.input,Local.choices))
   if(c.word().equals("你")&&c.consumed()==3)part=c;
  assertNotNull(part);Local.select(part);reportComposition(s,e);
  assertEquals("保留你ㄏㄠˇ",e.getText().toString());
  Local.enter();assertEquals(actions,s.actions);assertEquals("88ˇ",Local.input);
  s.onFinishInputView(false);
  assertEquals("保留你",e.getText().toString());
  begin(s,e,"原文");
  digits(board,"71");Local.chooseReading("ㄇㄚ");Local.setTone('ˇ');reportComposition(s,e);
  Local.enter();assertEquals("ㄇㄚˇ",Local.input);assertEquals(actions,s.actions);
  s.onUnbindInput();assertEquals("原文",e.getText().toString());
  begin(s,e,"");digits(board,"7288");Local.select(Local.choices.get(0));
  Local.enter();assertEquals(++actions,s.actions);assertEquals("你好",e.getText().toString());
  s.onFinishInputView(true);
  begin(s,e,"");digits(board,"7288");Pulse.guardEnter=false;
  Local.enter();assertEquals(actions,s.actions);assertEquals("7288",Local.input);
  s.onFinishInputView(true);
  for(int i=0;i<3;i++){
   begin(s,e,"");digits(board,"7288");reportComposition(s,e);
   if(i==0){Pulse.guardField=false;s.onFinishInputView(true);}
   if(i==1){Pulse.guardHide=false;s.onFinishInputView(false);}
   if(i==2){Pulse.guardApp=false;s.onUnbindInput();}
   assertEquals("ㄋㄧ_ㄏㄠ",e.getText().toString());
  }
  begin(s,e,"左右");e.setSelection(1);digits(board,"7288");reportComposition(s,e);
  s.onFinishInput();assertEquals("左右",e.getText().toString());
  begin(s,e,"原文");digits(board,"7288");reportComposition(s,e);
  s.ic.finishComposingText();s.onUpdateSelection(0,0,e.length(),e.length(),-1,-1);
  s.onFinishInputView(true);assertEquals("原文ㄋㄧ_ㄏㄠ",e.getText().toString());
  begin(s,e,"文字");digits(board,"7288");reportComposition(s,e);
  e.setText("不可刪除");e.setSelection(0,e.length());
  s.onFinishInputView(true);assertEquals("不可刪除",e.getText().toString());
  begin(s,e,"");digits(board,"7288");reportComposition(s,e);
  EditText other=new EditText(e.getContext());other.setText("新欄位");other.selectAll();
  s.ic=other.onCreateInputConnection(s.info);
  s.onFinishInputView(true);assertEquals("新欄位",other.getText().toString());
  begin(s,e,"");digits(board,"7288");reportComposition(s,e);
  s.ic=null;s.onFinishInputView(true);assertEquals("",Local.input);
  System.out.println("V29.4: Enter, tone, partial selection, field exit, hide, unbind, disabled guards, changed and detached editors OK");
  // V32.1: a new field may already be current before the finish callback.
  // Clean only the previously bound editor when its live composing span remains.
  for(boolean appSwitch:new boolean[]{false,true}){
   begin(s,e,"前文");digits(board,"7288");reportComposition(s,e);
   other.setText("新欄位不可刪除");other.selectAll();
   EditorInfo next=new EditorInfo();next.inputType=InputType.TYPE_CLASS_TEXT;
   next.packageName=appSwitch?"tw.nine.another":"tw.nine.host";next.fieldId=123;
   s.ic=other.onCreateInputConnection(next);s.info=next;
   s.onStartInput(next,false);
   assertEquals("前文",value(e));assertEquals("新欄位不可刪除",other.getText().toString());
   assertEquals("",Local.input);
   s.onStartInputView(next,false);
   assertEquals("新欄位不可刪除",other.getText().toString());
  }
  // Same-field restart must not discard the composition.
  begin(s,e,"原文");digits(board,"7288");reportComposition(s,e);
  s.onStartInput(s.info,true);s.onStartInputView(s.info,true);
  assertEquals("原文ㄋㄧ_ㄏㄠ",value(e));assertEquals("7288",Local.input);
  s.onWindowHidden();assertEquals("原文",value(e));assertEquals("",Local.input);
  // Clear via native empty composition when a styled span is missing but the
  // current editor exposes the exact text and an absolute collapsed cursor.
  begin(s,e,"原文");
  s.ic=new InputConnectionWrapper(s.ic,false){
   @Override public SurroundingText getSurroundingText(int before,int after,int flags){
    SurroundingText v=super.getSurroundingText(before,after,0);
    return v==null?null:new SurroundingText(v.getText().toString(),v.getSelectionStart(),v.getSelectionEnd(),v.getOffset());
   }
   @Override public ExtractedText getExtractedText(ExtractedTextRequest req,int flags){return null;}
   @Override public CharSequence getTextBeforeCursor(int count,int flags){CharSequence t=super.getTextBeforeCursor(count,0);return t==null?null:t.toString();}
  };
  s.onStartInputView(s.info,false);digits(board,"7288");
  s.onFinishInput();assertEquals("原文",value(e));
  // An old editor whose text was finalized must not be edited at all.
  begin(s,e,"原文");digits(board,"7288");reportComposition(s,e);s.ic.finishComposingText();
  other.setText("保留新欄位");s.ic=other.onCreateInputConnection(s.info);
  s.onStartInput(s.info,false);assertEquals("原文ㄋㄧ_ㄏㄠ",value(e));assertEquals("保留新欄位",other.getText().toString());
  System.out.println("V32.1: earlier field/app/window switching, old live span only, same-field restart, unstyled active and finalized old guard OK");

  s.getSharedPreferences(Pulse.PREF,0).edit().putBoolean("keyboardPreview",true).apply();
  begin(s,e,"原文");digits(board,"7288");Local.enter();
  assertEquals("原文",e.getText().toString());
  assertEquals("7288",Local.input);assertEquals(actions,s.actions);
  assertEquals("ㄋㄧ_ㄏㄠ",((TextView)((HorizontalScrollView)Bar.current.getChildAt(0)).getChildAt(0)).getText().toString());
  save(root,"keyboard-preview");
  Local.select(Local.choices.get(0));assertEquals("原文你好",e.getText().toString());
  Bar.current.getChildAt(0).performClick();assertEquals("原文",e.getText().toString());
  assertEquals("7288",Local.input);
  s.ic=null;s.onFinishInputView(true);assertEquals("原文",e.getText().toString());
  s.getSharedPreferences(Pulse.PREF,0).edit().remove("keyboardPreview").apply();
  System.out.println("V29.4: keyboard-only preview, candidate commit, undo and immediate disconnection OK");
 }
 static void move(Service s,EditText e,int a,int b,boolean finish){
  int old=e.getSelectionEnd();
  e.setSelection(a,b);
  if(finish)s.ic.finishComposingText();
  int cs=BaseInputConnection.getComposingSpanStart(e.getText());
  int ce=BaseInputConnection.getComposingSpanEnd(e.getText());
  s.onUpdateSelection(old,old,a,b,cs,ce);
 }
 static String value(EditText e){return e.getText().toString();}
 static void horizontalGesture(View board,int x,int y,int end){
  long at=SystemClock.uptimeMillis();
  for(int a:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP}){
   MotionEvent m=MotionEvent.obtain(at,at+(a==0?0:a==MotionEvent.ACTION_MOVE?45:80),a,a==0?x:end,y,0);
   board.dispatchTouchEvent(m);m.recycle();
  }
  shadowOf(Looper.getMainLooper()).idle();
 }
 static void pendingCursorSwipe(Service s,EditText e,NineBoard board,LinearLayout root){
  begin(s,e,"前文");
  final int[] arrows={0};
  s.ic=new InputConnectionWrapper(s.ic,false){
   @Override public boolean sendKeyEvent(KeyEvent event){
    if(event.getKeyCode()==KeyEvent.KEYCODE_DPAD_LEFT||event.getKeyCode()==KeyEvent.KEYCODE_DPAD_RIGHT){
     arrows[0]++;return true;
    }
    return super.sendKeyEvent(event);
   }
  };
  s.onStartInputView(s.info,false);layout(root);
  int y=board.getHeight()/8;
  horizontalGesture(board,600,y,300);
  assertTrue(arrows[0]>0);assertEquals("前文",value(e));
  arrows[0]=0;
  digits(board,"7288");reportComposition(s,e);
  String source=Local.input, text=value(e);
  int pos=e.getSelectionEnd();
  for(CursorMode mode:CursorMode.values()){
   Pulse.cursorMode=mode;
   horizontalGesture(board,600,y,300);
   horizontalGesture(board,300,y,600);
   // Side rail uses the same cursor recognizer.
   horizontalGesture(board,64,y,170);
   assertEquals(0,arrows[0]);
   assertEquals(source,Local.input);assertEquals(text,value(e));assertEquals(pos,e.getSelectionEnd());
  }
  Local.select(Local.choices.get(0));
  assertEquals("",Local.input);assertEquals("前文你好",value(e));
  horizontalGesture(board,600,y,300);assertTrue(arrows[0]>0);
  arrows[0]=0;
  digits(board,"7288");assertFalse(Local.input.isEmpty());
  Local.clearComposition();assertEquals("",Local.input);
  horizontalGesture(board,300,y,600);assertTrue(arrows[0]>0);
  Pulse.load(s);s.onFinishInputView(true);
  System.out.println("V32.3: real left/right and rail swipes blocked for all cursor modes during composition; no accidental selection or tap, restored after select and clear OK");
 }
 static void cursorModes(Service s,EditText e,NineBoard board,LinearLayout root)throws Exception{
  String prefix="你好\n",preview="ㄨㄛ_ㄕ";
  for(CursorMode mode:CursorMode.values()){
   begin(s,e,prefix);Pulse.cursorMode=mode;
   digits(board,"549");reportComposition(s,e);
   assertEquals(prefix+preview,value(e));assertEquals("我是",Local.choices.get(0).word());
   move(s,e,2,2,false);
   if(mode==CursorMode.FOLLOW){
    assertEquals("你好"+preview+"\n",value(e));
    assertEquals("549",Local.input);reportComposition(s,e);
    Local.select(Local.choices.get(0));assertEquals("你好我是\n",value(e));
   }else{
    assertEquals(2,e.getSelectionStart());assertEquals(2,e.getSelectionEnd());
    assertEquals("",Local.input);
    assertEquals(-1,BaseInputConnection.getComposingSpanStart(e.getText()));
    assertEquals(mode.name(),prefix+(mode==CursorMode.ORIGINAL?preview:
      mode==CursorMode.UNDO||mode==CursorMode.FIRST?"我是":""),value(e));
    s.onUpdateSelection(2,2,2,2,-1,-1);
    View action=Bar.current.getChildAt(0);
    if(mode==CursorMode.UNDO){
     assertEquals("復原自動選字",action.getContentDescription());
     action.performClick();assertEquals(prefix+preview,value(e));
     assertEquals("549",Local.input);reportComposition(s,e);
     Local.select(Local.choices.get(0));assertEquals(prefix+"我是",value(e));
    }else if(mode==CursorMode.SAVE){
     assertEquals("恢復暫存注音 "+preview,action.getContentDescription());
     shadowOf(Looper.getMainLooper()).idleFor(50,java.util.concurrent.TimeUnit.MILLISECONDS);
     assertEquals("↶ "+preview,((TextView)action).getText().toString());
     save(root,"cursor-save");
     move(s,e,1,1,false);Bar.current.getChildAt(0).performClick();
     assertEquals("你"+preview+"好\n",value(e));assertEquals("549",Local.input);
    }else assertEquals("貼上",action.getContentDescription());
   }
   s.onFinishInputView(true);
  }
  System.out.println("V29.5: six cursor modes on previous-line tap, original and relocated composition OK");
  begin(s,e,"甲乙丙");Pulse.cursorMode=CursorMode.UNDO;e.setSelection(1);digits(board,"549");reportComposition(s,e);
  move(s,e,e.length(),e.length(),true);
  assertEquals("甲我是乙丙",value(e));assertEquals(e.length(),e.getSelectionEnd());
  View undo=Bar.current.getChildAt(0);assertEquals("復原自動選字",undo.getContentDescription());
  e.setText("甲改字乙丙");e.setSelection(e.length());undo.performClick();
  assertEquals("甲改字乙丙",value(e));
  s.onFinishInputView(true);
  begin(s,e,prefix);Pulse.cursorMode=CursorMode.UNDO;digits(board,"549");reportComposition(s,e);move(s,e,2,2,false);
  undo=Bar.current.getChildAt(0);
  shadowOf(Looper.getMainLooper()).idleFor(16,java.util.concurrent.TimeUnit.SECONDS);
  undo.performClick();assertEquals(prefix+"我是",value(e));
  assertEquals("貼上",Bar.current.getChildAt(0).getContentDescription());s.onFinishInputView(true);
  begin(s,e,"左右");Pulse.cursorMode=CursorMode.CLEAR;
  e.setSelection(1);digits(board,"7288");reportComposition(s,e);move(s,e,0,e.length(),false);
  assertEquals("左右",value(e));assertEquals(0,e.getSelectionStart());assertEquals(2,e.getSelectionEnd());
  s.onFinishInputView(true);
  begin(s,e,prefix);Pulse.cursorMode=CursorMode.SAVE;digits(board,"549");reportComposition(s,e);move(s,e,2,2,false);
  View saved=Bar.current.getChildAt(0);digits(board,"72");saved.performClick();
  assertEquals("72",Local.input);s.onFinishInputView(true);
  begin(s,e,prefix);digits(board,"549");reportComposition(s,e);
  int old=e.length();e.setText(prefix+"原文保留");e.setSelection(2);
  s.onUpdateSelection(old,old,2,2,-1,-1);assertEquals(prefix+"原文保留",value(e));
  s.onFinishInputView(true);
  begin(s,e,prefix);digits(board,"549");reportComposition(s,e);move(s,e,2,2,false);
  undo=Bar.current.getChildAt(0);s.onFinishInputView(true);
  begin(s,e,"新欄位");undo.performClick();assertEquals("新欄位",value(e));s.onFinishInputView(true);
  // Simulate an editor finishing after queuing a move that still reports the old span.
  begin(s,e,prefix);Pulse.cursorMode=CursorMode.UNDO;digits(board,"549");reportComposition(s,e);
  old=e.length();e.setSelection(2);s.ic.finishComposingText();
  s.onUpdateSelection(old,old,2,2,prefix.length(),old);
  assertEquals(prefix+"我是",value(e));assertEquals(2,e.getSelectionEnd());s.onFinishInputView(true);
  begin(s,e,prefix);Pulse.cursorMode=CursorMode.UNDO;digits(board,"549");reportComposition(s,e);
  Local.choices=java.util.Collections.singletonList(new ZhuyinEngine.Choice("我","ㄨㄛ",2));
  move(s,e,2,2,false);
  assertEquals(prefix,value(e));Bar.current.getChildAt(0).performClick();
  assertEquals("549",Local.input);assertEquals("你好"+preview+"\n",value(e));s.onFinishInputView(true);
  begin(s,e,prefix);Pulse.cursorMode=CursorMode.FOLLOW;digits(board,"549");reportComposition(s,e);
  move(s,e,0,2,false);assertEquals(prefix,value(e));
  Bar.current.getChildAt(0).performClick();assertEquals(prefix,value(e));
  // A follow-up selection callback after composing span removal shows the
  // selection tools without losing the suspended phonetic draft.
  s.onUpdateSelection(0,2,0,2,-1,-1);
  assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
  move(s,e,1,1,false);Bar.current.getChildAt(0).performClick();assertEquals("你"+preview+"好\n",value(e));
  s.onFinishInputView(true);
  System.out.println("V29.5: queued span removal, prefix fallback and selection-safe restore OK");
  System.out.println("V29.5: lost span, offsets, changed text, expiry, selection, typing and field isolation OK");
 }
 static void manualSelection(Service s,EditText e,LinearLayout root,View anchor)throws Exception{
  String text="前綴繁體中文\n體驗 🐉 後綴";
  String part="繁體中文\n體驗 🐉";
  int start=text.indexOf(part),end=start+part.length();
  ClipboardManager clipboard=(ClipboardManager)s.getSystemService(Context.CLIPBOARD_SERVICE);
  for(PanelMode mode:PanelMode.values()){
   Local.dismiss();if(mode==PanelMode.ENGLISH)Bar.current.getChildAt(2).performClick();
   if(mode==PanelMode.DIGITS)Bar.current.getChildAt(3).performClick();
   e.setText(text);move(s,e,start,start,false);
   clipboard.setPrimaryClip(ClipData.newPlainText("","before"));
   move(s,e,end,start,false); // reverse selection, including emoji and newline
   assertEquals(6,Bar.current.getChildCount());
   assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
   assertEquals("複製",Bar.current.getChildAt(2).getContentDescription());
   assertTrue(Bar.current.getChildAt(3) instanceof Space);
   assertEquals("設定",Bar.current.getChildAt(4).getContentDescription());
   assertEquals("before",clipboard.getPrimaryClip().getItemAt(0).getText().toString());
   View copy=Bar.current.getChildAt(2),convert=Bar.current.getChildAt(1);
   copy.performClick();assertEquals(part,clipboard.getPrimaryClip().getItemAt(0).getText().toString());
   assertEquals(text,value(e));assertEquals(start,Math.min(e.getSelectionStart(),e.getSelectionEnd()));
   assertEquals(end,Math.max(e.getSelectionStart(),e.getSelectionEnd()));
   move(s,e,start,start+2,false); // drag selection handles
   copy.performClick();convert.performClick(); // detached buttons must not act on a new range
   assertEquals(text,value(e));assertEquals(part,clipboard.getPrimaryClip().getItemAt(0).getText().toString());
   assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
   Bar.current.getChildAt(2).performClick();assertEquals("繁體",clipboard.getPrimaryClip().getItemAt(0).getText().toString());
   move(s,e,start,end,false);
   if(mode==PanelMode.ZHUYIN)save(root,"manual-selection");
   Bar.current.getChildAt(1).performClick();
   String result="繁体中文\n体验 🐉";
   assertEquals(text.substring(0,start)+result+text.substring(end),value(e));
   assertEquals(start+result.length(),e.getSelectionStart());assertEquals(e.getSelectionStart(),e.getSelectionEnd());
   assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
   assertEquals(mode.languageLabel(),((TextView)Bar.current.getChildAt(2)).getText());
   assertEquals(mode.numbersLabel(),((TextView)Bar.current.getChildAt(3)).getText());
   // Already-simplified text at a nonzero position collapses to its true absolute end.
   move(s,e,start,start+2,false);Bar.current.getChildAt(1).performClick();
   assertEquals(start+2,e.getSelectionStart());assertEquals(start+2,e.getSelectionEnd());
   move(s,e,1,3,false);move(s,e,2,2,false);
   assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  }
  Local.dismiss();
  e.setText("前繁體中繁體後");
  move(s,e,1,3,false);View stale=Bar.current.getChildAt(1);
  e.setSelection(4,6); // same selected text, different bounds, no callback yet
  stale.performClick();assertEquals("前繁體中繁體後",value(e));
  move(s,e,4,6,false);
  Bar.current.getChildAt(1).performClick();assertEquals("前繁體中繁体後",value(e));

  // Simulate a clipped extraction window with a nonzero start offset.
  InputConnection base=s.ic;
  s.ic=new InputConnectionWrapper(base,false){
   @Override public SurroundingText getSurroundingText(int a,int b,int flags){return null;}
   @Override public ExtractedText getExtractedText(ExtractedTextRequest rq,int flags){
    ExtractedText x=new ExtractedText();
    x.startOffset=1;x.text="繁體";x.selectionStart=0;x.selectionEnd=2;return x;
   }
  };
  e.setText("前繁體後");move(s,e,1,3,false);
  Bar.current.getChildAt(1).performClick();assertEquals("前繁体後",value(e));
  assertEquals(3,e.getSelectionEnd());
  s.ic=base;
  // Editors that truncate the selected text or cannot provide its bounds
  // must not show a potentially unsafe conversion action.
  s.ic=new InputConnectionWrapper(base,false){
   @Override public CharSequence getSelectedText(int flags){return "繁";}
  };
  e.setText("前繁體後");move(s,e,1,3,false);
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  s.ic=base;
  int originalType=s.info.inputType;
  s.info.inputType=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD;
  move(s,e,1,3,false);assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  s.info.inputType=originalType;
  move(s,e,1,3,false);assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
  move(s,e,0,0,false);
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  System.out.println("V30.5: manual selection all modes, reverse/multiline/emoji, drag handles, copy, partial conversion, absolute cursor, offset, stale and private field protection OK");
 }
 static void clipboardHistory(Service s,EditText e,LinearLayout root,View deck)throws Exception{
  ClipboardManager cm=(ClipboardManager)s.getSystemService(Context.CLIPBOARD_SERVICE);
  assertTrue(ClipboardHistory.replace(s,java.util.Collections.emptyList()));
  cm.setPrimaryClip(ClipData.newPlainText("","@gmail.com"));shadowOf(Looper.getMainLooper()).idle();
  assertEquals("@gmail.com",ClipboardHistory.entries(s).get(0).text);
  cm.setPrimaryClip(ClipData.newPlainText("","您好，已收到您的訊息。"));shadowOf(Looper.getMainLooper()).idle();
  cm.setPrimaryClip(ClipData.newPlainText("","@gmail.com"));shadowOf(Looper.getMainLooper()).idle();
  assertEquals(2,ClipboardHistory.entries(s).size());
  View paste=Bar.current.getChildAt(0);
  assertTrue(paste.isLongClickable());
  // Real long press and release must not also invoke the normal paste action.
  String before=value(e);long now=SystemClock.uptimeMillis();
  MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,paste.getWidth()/2f,paste.getHeight()/2f,0);
  paste.dispatchTouchEvent(down);down.recycle();
  shadowOf(Looper.getMainLooper()).idleFor(ViewConfiguration.getLongPressTimeout()+100,java.util.concurrent.TimeUnit.MILLISECONDS);
  MotionEvent up=MotionEvent.obtain(now,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,paste.getWidth()/2f,paste.getHeight()/2f,0);
  paste.dispatchTouchEvent(up);up.recycle();
  assertEquals(before,value(e));assertTrue(ClipboardPanel.visible());layout(root);
  assertEquals(View.GONE,deck.getVisibility());assertEquals(PanelMode.ZHUYIN,Local.mode);
  LinearLayout panel=(LinearLayout)root.getChildAt(2);
  LinearLayout header=(LinearLayout)panel.getChildAt(0);
  LinearLayout list=(LinearLayout)((ScrollView)panel.getChildAt(1)).getChildAt(0);
  assertEquals(4,list.getChildCount());
  ((LinearLayout)list.getChildAt(0)).getChildAt(1).performClick();
  assertTrue(ClipboardHistory.entries(s).get(0).pinned);
  cm.setPrimaryClip(ClipData.newPlainText("","https://github.com/"));shadowOf(Looper.getMainLooper()).idle();
  cm.setPrimaryClip(ClipData.newPlainText("","2027/01/01"));shadowOf(Looper.getMainLooper()).idle();
  cm.setPrimaryClip(ClipData.newPlainText("","這是一段先前複製的文字，可點一下直接貼上。"));shadowOf(Looper.getMainLooper()).idle();
  layout(root);save(root,"clipboard");
  header.getChildAt(4).performClick();
  LinearLayout keys=(LinearLayout)panel.getChildAt(3);
  ((LinearLayout)keys.getChildAt(4)).getChildAt(0).performClick(); // ABC
  ((LinearLayout)keys.getChildAt(1)).getChildAt(4).performClick(); // g
  ((LinearLayout)keys.getChildAt(2)).getChildAt(6).performClick(); // m
  assertEquals(before,value(e));
  assertEquals("@gmail.com",((TextView)((LinearLayout)list.getChildAt(0)).getChildAt(0)).getText().toString());
  ((LinearLayout)panel.getChildAt(1)).getChildAt(1).performClick(); // clear
  ((LinearLayout)panel.getChildAt(1)).getChildAt(2).performClick(); // done
  assertEquals(before,value(e));
  assertEquals("@gmail.com",((TextView)((LinearLayout)list.getChildAt(0)).getChildAt(0)).getText().toString());
  ((LinearLayout)list.getChildAt(2)).getChildAt(2).performClick();
  assertEquals(4,ClipboardHistory.entries(s).size());
  header.getChildAt(2).performClick();assertEquals(1,ClipboardHistory.entries(s).size());
  ((LinearLayout)list.getChildAt(0)).getChildAt(0).performClick();
  assertEquals(before+"@gmail.com",value(e));assertFalse(ClipboardPanel.visible());assertEquals(View.VISIBLE,deck.getVisibility());
  e.setText(before);move(s,e,before.length(),before.length(),false);
  // Sensitive metadata is respected even in an ordinary field.
  ClipData sensitive=ClipData.newPlainText("","secret");
  PersistableBundle flags=new PersistableBundle();flags.putBoolean("android.content.extra.IS_SENSITIVE",true);
  sensitive.getDescription().setExtras(flags);
  cm.setPrimaryClip(sensitive);shadowOf(Looper.getMainLooper()).idle();
  assertEquals(1,ClipboardHistory.entries(s).size());
  // Password and no-personalized-learning contexts cannot read history.
  EditorInfo privacy=new EditorInfo();privacy.inputType=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD;
  assertFalse(ClipboardHistory.allowed(privacy));privacy.inputType=InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD;
  assertFalse(ClipboardHistory.allowed(privacy));privacy.inputType=InputType.TYPE_CLASS_TEXT;privacy.imeOptions=EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING;
  assertFalse(ClipboardHistory.allowed(privacy));
  // Exact capacity and persistent pinned rows; a too-long item is not stored.
  for(int i=0;i<103;i++)assertTrue(ClipboardHistory.record(s,"item"+i));
  assertEquals(101,ClipboardHistory.entries(s).size());
  assertTrue(ClipboardHistory.entries(s).stream().anyMatch(x->x.pinned&&x.text.equals("@gmail.com")));
  assertFalse(ClipboardHistory.entries(s).stream().anyMatch(x->x.text.equals("item0")));
  assertTrue(ClipboardHistory.clearRecent(s));assertEquals(1,ClipboardHistory.entries(s).size());
  assertTrue(ClipboardHistory.delete(s,"@gmail.com"));assertTrue(ClipboardHistory.entries(s).isEmpty());
  // Closing the panel restores the previous keyboard mode.
  for(PanelMode mode:PanelMode.values()){
   if(mode!=PanelMode.ZHUYIN)Local.open(deck,mode==PanelMode.DIGITS,false);
   Bar.current.getChildAt(0).performLongClick();assertTrue(ClipboardPanel.visible());
   LinearLayout head=(LinearLayout)((LinearLayout)root.getChildAt(2)).getChildAt(0);head.getChildAt(3).performClick();
   assertFalse(ClipboardPanel.visible());assertEquals(mode,Local.mode);Local.dismiss();
  }
  assertTrue(ClipboardHistory.replace(s,java.util.Collections.emptyList()));
  System.out.println("V30.7: clipboard listener, real hold, dedupe, pin, scroll, delete, clear, full paste, mode preservation, sensitive/private and capacity OK");
 }
 @Test public void keyboard()throws Exception{
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  assertNotNull(Robolectric.buildActivity(DictionaryActivity.class).setup().get());
  Options options=Robolectric.buildActivity(Options.class).setup().get();
  assertNotNull(options);settings(options);
  System.out.println("host package="+host.getPackageName());
  assertNotEquals(0,host.getResources().getIdentifier("chinese_symbol","array",host.getPackageName()));
  EditText editor=new EditText(host);
  Service s=Robolectric.buildService(Service.class).create().get();
  s.info.inputType=InputType.TYPE_CLASS_TEXT;s.info.packageName="tw.nine.host";
  s.ic=editor.onCreateInputConnection(s.info);
  LinearLayout root=(LinearLayout)s.onCreateInputView();
  host.setContentView(root);layout(root);
  assertNull(Local.engine);
  s.onStartInputView(s.info,false);
  for(int retry=0;retry<500&&Local.engine==null;retry++){Thread.sleep(20);shadowOf(Looper.getMainLooper()).idle();}
  assertNotNull(Local.engine);
  shadowOf(Looper.getMainLooper()).idle();
  layout(root);
  FrameLayout deck=(FrameLayout)root.getChildAt(1);
  NineBoard board=(NineBoard)deck.getChildAt(0);
  int h=board.getHeight();
  FrameLayout side=(FrameLayout)board.getChildAt(0);
  assertTrue(((ScrollView)side.getChildAt(1)).getChildAt(0) instanceof RailLines);
  assertTrue(((ReadingRail)side.getChildAt(0)).column instanceof RailLines);
  System.out.println("keyboard "+board.getWidth()+"x"+h+" toolbar "+Bar.current.getHeight());
  assertEquals(1080,board.getWidth());assertEquals(762,h);
  assertEquals(1,board.nineGroup(275,95));assertEquals(0,board.nineGroup(540,666));
  assertEquals(6,Bar.current.getChildCount());
  assertEquals("貼上",Bar.current.getChildAt(0).getContentDescription());
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  assertEquals("EN",((TextView)Bar.current.getChildAt(2)).getText());
  assertEquals("123",((TextView)Bar.current.getChildAt(3)).getText());
  assertEquals("設定",Bar.current.getChildAt(4).getContentDescription());
  assertEquals("收起",Bar.current.getChildAt(5).getContentDescription());
  assertTrue(Bar.current.getChildAt(0).getWidth()>0);
  View toggle=board.getChildAt(14); // Side rail, 12 upper keys, ?123, 中En
  assertEquals("切換英文，長按 Emoji 選擇",toggle.createAccessibilityNodeInfo().getContentDescription());
  assertEquals("ABC",((TextView)((FrameLayout)toggle).getChildAt(0)).getText().toString());
  save(root,"zh");
  for(int index:new int[]{0,1,4,5}){
   ImageButton b=(ImageButton)Bar.current.getChildAt(index);
   assertEquals(180,b.getWidth());assertNotNull(b.getDrawable());
  }
  clipboardHistory(s,editor,root,deck);
  for(String emoji:new String[]{"🇹🇼","👨‍👩‍👧‍👦","👍🏽","1️⃣","❤️","👩🏽‍💻","é"}){
   editor.setText("甲"+emoji+"乙");move(s,editor,1+emoji.length(),1+emoji.length(),false);
   Local.delete();assertEquals("甲乙",value(editor));
  }
  editor.setText("");move(s,editor,0,0,false);
  System.out.println("V32.0 emoji grapheme deletion (7 types), clipboard search isolation OK");
  // Editor's standard select-all context menu action; clipboard only changes on Copy.
  String sample="中文 Swype 123\n第二行 🐉";
  ClipboardManager clipboard=(ClipboardManager)s.getSystemService(Context.CLIPBOARD_SERVICE);
  assertNotNull(clipboard);
  clipboard.setPrimaryClip(ClipData.newPlainText("","before"));
  editor.setText(sample);
  for(PanelMode mode:PanelMode.values()){
   Local.dismiss();
   if(mode==PanelMode.ENGLISH)Bar.current.getChildAt(2).performClick();
   if(mode==PanelMode.DIGITS)Bar.current.getChildAt(3).performClick();
   assertEquals(mode,Local.mode);
   move(s,editor,1,1,false);
   clipboard.setPrimaryClip(ClipData.newPlainText("","before"));
   Bar.current.getChildAt(1).performClick();
   layout(root);
   assertEquals(6,Bar.current.getChildCount());
   assertEquals("貼上",Bar.current.getChildAt(0).getContentDescription());
   assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
   ImageButton copy=(ImageButton)Bar.current.getChildAt(2);
   assertEquals("複製",copy.getContentDescription());
   assertTrue(copy.getDrawable() instanceof android.graphics.drawable.VectorDrawable);
   assertTrue(Bar.current.getChildAt(3) instanceof Space);
   assertFalse(Bar.current.getChildAt(3).isClickable());
   assertEquals("設定",Bar.current.getChildAt(4).getContentDescription());
   assertEquals("收起",Bar.current.getChildAt(5).getContentDescription());
   assertEquals(180,copy.getWidth());assertEquals(180,Bar.current.getChildAt(4).getWidth());
   assertEquals("before",clipboard.getPrimaryClip().getItemAt(0).getText().toString());
   copy.performClick();
   assertEquals(sample,clipboard.getPrimaryClip().getItemAt(0).getText().toString());
   assertEquals(sample,value(editor));
   assertEquals(0,editor.getSelectionStart());assertEquals(sample.length(),editor.getSelectionEnd());
   assertEquals("複製",Bar.current.getChildAt(2).getContentDescription());
   if(mode==PanelMode.ZHUYIN)save(root,"select-all");
   move(s,editor,1,1,false);
   assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
   assertEquals(mode.languageLabel(),((TextView)Bar.current.getChildAt(2)).getText());
   assertEquals(mode.numbersLabel(),((TextView)Bar.current.getChildAt(3)).getText());
   clipboard.setPrimaryClip(ClipData.newPlainText("","unchanged"));
   copy.performClick();
   assertEquals("unchanged",clipboard.getPrimaryClip().getItemAt(0).getText().toString());
  }
  Local.dismiss();
  Bar.current.getChildAt(1).performClick();
  View staleCopy=Bar.current.getChildAt(2);
  editor.setSelection(0,1); // Selection callback has not arrived yet.
  staleCopy.performClick();
  assertEquals("unchanged",clipboard.getPrimaryClip().getItemAt(0).getText().toString());
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  assertEquals(sample,value(editor));
  move(s,editor,0,0,false);
  System.out.println("V30.3: all three layouts, select-all toolbar, copy/clipboard, unchanged text and selection, stale action and restored buttons OK");
  for(int cursor:new int[]{0,3,sample.length()}){
   move(s,editor,cursor,cursor,false);
   Bar.current.getChildAt(1).performClick();
   shadowOf(Looper.getMainLooper()).idle();
   assertEquals(sample,editor.getText().toString());
   assertEquals(0,editor.getSelectionStart());assertEquals(sample.length(),editor.getSelectionEnd());
   assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
  }
  move(s,editor,0,0,false);
  String traditional="繁體中文 體驗與選擇\nSwype 123 🐉";
  String simplified="繁体中文 体验与选择\nSwype 123 🐉";
  editor.setText(traditional);move(s,editor,traditional.length(),traditional.length(),false);
  Bar.current.getChildAt(1).performClick();
  assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
  View converted=Bar.current.getChildAt(1);
  converted.performClick();assertEquals(simplified,value(editor));
  assertEquals(simplified.length(),editor.getSelectionStart());assertEquals(simplified.length(),editor.getSelectionEnd());
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  assertTrue(Bar.current.getChildAt(1) instanceof ImageButton);
  assertEquals("EN",((TextView)Bar.current.getChildAt(2)).getText());
  assertEquals("123",((TextView)Bar.current.getChildAt(3)).getText());
  converted.performClick();assertEquals(simplified,value(editor)); // stale conversion cannot change text
  Bar.current.getChildAt(1).performClick(); // already simplified
  assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
  Bar.current.getChildAt(1).performClick();assertEquals(simplified,value(editor));
  assertEquals(simplified.length(),editor.getSelectionStart());assertEquals(simplified.length(),editor.getSelectionEnd());
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  editor.setText(traditional);move(s,editor,traditional.length(),traditional.length(),false);
  Bar.current.getChildAt(1).performClick();
  View stale=Bar.current.getChildAt(1);move(s,editor,1,1,false);
  stale.performClick();assertEquals(traditional,value(editor));
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  Bar.current.getChildAt(1).performClick();move(s,editor,0,3,false);
  assertEquals("简体",((TextView)Bar.current.getChildAt(1)).getText().toString());
  move(s,editor,0,0,false);
  assertEquals("全選",Bar.current.getChildAt(1).getContentDescription());
  System.out.println("V30.1: select-all → simplified → collapsed selection; unchanged text, multiline, emoji, stale action and cancellation OK");
  manualSelection(s,editor,root,deck);
  editor.setText("");move(s,editor,0,0,false);
  Bar.current.getChildAt(1).performClick();
  assertEquals("",editor.getText().toString());
  android.view.inputmethod.InputConnection original=s.ic;
  s.ic=new android.view.inputmethod.InputConnectionWrapper(original,false){
   @Override public boolean performContextMenuAction(int id){
    assertEquals(android.R.id.selectAll,id);return false;
   }
  };
  Bar.current.getChildAt(1).performClick();
  assertEquals("",editor.getText().toString());
  s.ic=original;
  System.out.println("V29.3: select all from three cursor positions, multiline, empty and unsupported editors OK");
  Bar.current.getChildAt(4).performClick();
  assertEquals(Options.class.getName(),shadowOf(s).getNextStartedActivity().getComponent().getClassName());
  for(int code:new int[]{7,2,8,8}){
   int col=(code-1)%3,row=(code-1)/3;
   tap(board,281+259*col,h*(2*row+1)/8);
  }
  assertEquals("7288",Local.input);assertEquals("ㄋㄧ_ㄏㄠ",editor.getText().toString());
  assertEquals("你好",Local.choices.get(0).word());
  save(root,"phrase");
  CandidatePanel.toggle(Bar.current);
  assertTrue(CandidatePanel.visible());
  CandidatePanel.close();
  Local.select(Local.choices.get(0));
  assertEquals("你好",editor.getText().toString());
  shadowOf(Looper.getMainLooper()).idle();save(root,"accepted");
  assertEquals("復原選字",Bar.current.getChildAt(0).getContentDescription());
  assertEquals(1,Learning.get(s).scores.size());
  Bar.current.getChildAt(0).performClick();
  assertEquals("7288",Local.input);assertEquals("ㄋㄧ_ㄏㄠ",editor.getText().toString());
  assertEquals(0,Learning.get(s).scores.size());
  Local.select(Local.choices.get(0));
  tap(board,72,58);assertEquals("你好，",editor.getText().toString());
  tap(board,280,h*7/8);assertEquals(PanelMode.ENGLISH,Local.mode);
  layout(root);assertEquals(2,deck.getChildCount());
  save(root,"english");
  LinearLayout keys=(LinearLayout)deck.getChildAt(1);
  LinearLayout letters3=(LinearLayout)keys.getChildAt(2);
  FrameLayout z=(FrameLayout)letters3.getChildAt(1);
  assertEquals("z",z.getContentDescription());assertEquals(2,z.getChildCount());
  assertTrue(z.isLongClickable());assertEquals("-",((TextView)z.getChildAt(1)).getText().toString());
  assertEquals("你好，",value(editor));
  FrameLayout x=(FrameLayout)letters3.getChildAt(2);
  assertTrue(x.isLongClickable());assertEquals("!",((TextView)x.getChildAt(1)).getText().toString());
  letters3.getChildAt(0).performClick();
  assertEquals("Z",z.getContentDescription());assertTrue(z.isLongClickable());
  assertEquals("你好，",value(editor));
  z.performClick();assertEquals("你好，Z",value(editor));
  Local.delete();assertEquals("你好，",value(editor));assertEquals("z",z.getContentDescription());
  System.out.println("V33.4: Z/z has hyphen alternate; uppercase, normal entry and X alternate preserved");
  ((LinearLayout)keys.getChildAt(0)).getChildAt(0).performClick();
  assertEquals("你好，q",editor.getText().toString());
  LinearLayout englishBottom=(LinearLayout)keys.getChildAt(3);
  assertEquals(6,englishBottom.getChildCount());
  assertEquals(19f,((LinearLayout.LayoutParams)englishBottom.getChildAt(0).getLayoutParams()).weight,0f);
  assertEquals(16f,((LinearLayout.LayoutParams)englishBottom.getChildAt(1).getLayoutParams()).weight,0f);
  assertEquals("開啟符號表",englishBottom.getChildAt(0).getContentDescription());
  assertEquals("返回九鍵注音",englishBottom.getChildAt(1).getContentDescription());
  assertEquals("中",((TextView)((FrameLayout)englishBottom.getChildAt(1)).getChildAt(0)).getText().toString());
  englishBottom.getChildAt(0).performClick();layout(root);
  for(int page=0;page<2;page++){
   LinearLayout bottom=(LinearLayout)keys.getChildAt(3);
   assertEquals(7,bottom.getChildCount());
   assertEquals("返回英文鍵盤",bottom.getChildAt(0).getContentDescription());
   assertEquals(50f,((LinearLayout.LayoutParams)bottom.getChildAt(0).getLayoutParams()).weight,0f);
   ((LinearLayout)keys.getChildAt(2)).getChildAt(0).performClick();
  }
  ((LinearLayout)keys.getChildAt(3)).getChildAt(0).performClick();
  assertEquals(6,((LinearLayout)keys.getChildAt(3)).getChildCount());
  ((LinearLayout)keys.getChildAt(3)).getChildAt(0).performClick();
  System.out.println("V30.7: wider English switches and ABC on both symbol pages, no Swype keys OK");
  ((LinearLayout)keys.getChildAt(0)).getChildAt(0).performClick();
  assertEquals("你好，q1",editor.getText().toString());
  Local.dismiss();tap(board,60,h*7/8);assertEquals(PanelMode.DIGITS,Local.mode);
  save(root,"digits");
  LinearLayout numberPanel=(LinearLayout)deck.getChildAt(1);
  String[] rightLabels={"退格","切換","語音輸入","換行"};
  for(int row=0;row<4;row++){
   LinearLayout line=(LinearLayout)numberPanel.getChildAt(row);
   View last=line.getChildAt(line.getChildCount()-1);
   assertEquals(rightLabels[row],last.getContentDescription());
   if(row==1)assertEquals("切換",((TextView)((FrameLayout)last).getChildAt(0)).getText().toString());
  }
  numberShortcuts(s,editor,root,deck);
  numberPanel=Local.panel;
  KeyPanel.numberKey("7");
  LinearLayout switchRow=(LinearLayout)numberPanel.getChildAt(1);
  switchRow.getChildAt(switchRow.getChildCount()-1).performClick();
  assertEquals(PanelMode.DIGITS,Local.mode);assertEquals("你好，q17",editor.getText().toString());
  Local.dismiss();
  System.out.println("V30.2: numeric right column delete, picker text, microphone, Enter; picker action OK");
  tap(board,1000,h/8);assertEquals("你好，q1",editor.getText().toString());
  s.onFinishInputView(true);
  s.onStartInputView(s.info,false);
  String pre=editor.getText().toString();
  for(char ch:"72ˇ88ˇ".toCharArray())Local.append(""+ch);
  Local.select(Local.choices.get(0));
  assertEquals(pre+"你好",editor.getText().toString());
  Bar.current.getChildAt(0).performClick();
  assertEquals("72ˇ88ˇ",Local.input);
  assertEquals(pre+"ㄋㄧˇ_ㄏㄠˇ",editor.getText().toString());
  ZhuyinEngine.Choice single=null;
  for(ZhuyinEngine.Choice c:Local.engine.expandedForPick(Local.input,Local.choices))
   if(c.word().equals("你")&&c.consumed()==3)single=c;
  assertNotNull(single);Local.select(single);
  assertEquals(pre+"你ㄏㄠˇ",editor.getText().toString());
  Bar.current.getChildAt(0).performClick();
  assertEquals(pre+"ㄋㄧˇ_ㄏㄠˇ",editor.getText().toString());
  Local.select(Local.choices.get(0));
  View oldUndo=Bar.current.getChildAt(0);
  editor.setSelection(0);oldUndo.performClick();assertEquals(pre+"你好",editor.getText().toString());
  assertEquals("",Local.input);
  editor.setSelection(editor.length());Local.commit("，");
  Local.append("6");
  for(ZhuyinEngine.Choice c:Local.choices)if(c.word.equals("吃")){Local.select(c);break;}
  assertTrue(editor.getText().toString().endsWith("吃"));
  Local.append("0");Local.append("3");
  assertEquals("飯",Local.choices.get(0).word());
  Pulse.smart=false;Local.update();assertEquals("蘭",Local.choices.get(0).word());
  Pulse.smart=true;Local.update();assertEquals("飯",Local.choices.get(0).word());
  Local.select(Local.choices.get(0));
  shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(16));
  assertNotEquals("復原選字",Bar.current.getChildAt(0).getContentDescription());
  System.out.println("Undo: tone, partial, stale cursor, expiry and contextual ranking on/off OK");
  s.onFinishInputView(true);
  editor.setText("");editor.setSelection(0);
  s.ic=editor.onCreateInputConnection(s.info);
  s.onStartInputView(s.info,false);
  digits(board,"86154");
  assertEquals("很多",Local.choices.get(0).word());assertEquals("ㄏㄣ_ㄉㄨㄛ",editor.getText().toString());
  digits(board,"0");assertEquals("ㄏㄣ_ㄉㄨㄛ_ㄖ",editor.getText().toString());
  digits(board,"6");
  assertEquals("很多人",Local.choices.get(0).word());assertEquals("ㄏㄣ_ㄉㄨㄛ_ㄖㄣ",editor.getText().toString());
  save(root,"many");
  tap(board,1000,h/8);tap(board,1000,h/8);
  assertEquals("很多",Local.choices.get(0).word());
  digits(board,"06");
  assertEquals("很多人",Local.choices.get(0).word());
  assertEquals("很多人",Local.engine.expandedForPick(Local.input,Local.choices).get(0).word());
  tap(Bar.current,95,60);assertEquals("很多人",editor.getText().toString());
  if(Bar.current.getChildCount()==2&&"略過新增詞彙".equals(Bar.current.getChildAt(1).getContentDescription()))Bar.current.getChildAt(1).performClick();
  assertEquals("復原選字",Bar.current.getChildAt(0).getContentDescription());
  Bar.current.getChildAt(0).performClick();
  assertEquals("8615406",Local.input);assertEquals("ㄏㄣ_ㄉㄨㄛ_ㄖㄣ",editor.getText().toString());
  digits(board,"10318");assertEquals("很多人都知道",Local.choices.get(0).word());
  tap(board,800,h*7/8);assertEquals("很多人都知道",editor.getText().toString());
  System.out.println("V23: 86154 + 06, partial reading, grid, backspace, candidate tap, undo and extended space commit OK");
  s.onFinishInputView(true);
  editor.setText("");editor.setSelection(0);
  s.ic=editor.onCreateInputConnection(s.info);
  s.onStartInputView(s.info,false);
  digits(board,"71");
  ReadingRail rail=Local.rails.iterator().next();
  layout(root);
  for(int j=0;j<rail.column.getChildCount();j++){
    View row=rail.column.getChildAt(j);
    if(row instanceof TextView)assertTrue(((TextView)row).getTextSize()<=Local.dp(host,
        ZhuyinEngine.TONES.contains(((TextView)row).getText())?Pulse.toneDp:12));
  }
  Local.chooseReading("ㄇㄚ");
  shadowOf(Looper.getMainLooper()).idle();
  save(root,"tones");
  assertEquals("下一個聲調",toggle.createAccessibilityNodeInfo().getContentDescription());
  for(char mark:"ˉˊˇˋ˙ˉ".toCharArray()){
    tap(board,280,h*7/8);layout(root);
    assertEquals(PanelMode.ZHUYIN,Local.mode);
    assertEquals("ㄇㄚ"+mark,Local.input);
    assertEquals(Local.input,editor.getText().toString());
    assertTrue(rail.column.getChildAt(ZhuyinEngine.TONES.indexOf(mark)).isSelected());
    assertFalse(Local.choices.isEmpty());
  }
  assertEquals(5,rail.column.getChildCount());
  assertEquals(Geometry.y(h,3),rail.getHeight());
  for(int i=0;i<5;i++){
    layout(root);
    TextView tone=(TextView)rail.column.getChildAt(i);
    assertEquals(ZhuyinEngine.TONES.substring(i,i+1),tone.getText().toString());
    assertEquals(Local.dp(host,26),tone.getTextSize(),0.1);
    assertEquals(1,tone.getLineCount());
    assertTrue(tone.getLayout().getHeight()<=tone.getHeight());
    assertTrue(tone.getLayout().getLineWidth(0)<=tone.getWidth()-tone.getPaddingLeft()-tone.getPaddingRight());
    System.out.println("Tone "+tone.getText()+" size "+tone.getTextSize()+"px bounds "+tone.getWidth()+"x"+tone.getHeight());
    tap(board,64,tone.getTop()+tone.getHeight()/2);
    assertTrue(Local.input.endsWith(ZhuyinEngine.TONES.substring(i,i+1)));
    assertTrue(rail.column.getChildAt(i).isSelected());
    assertFalse(Local.choices.isEmpty());
    if(i==2)save(root,"third");
  }
  System.out.println("Five tone taps, single line and no overflow OK");
  Local.setTone('ˇ');tap(board,280,h*7/8);assertEquals("ㄇㄚˋ",Local.input);
  for(int dp:new int[]{16,22,36}){
    Pulse.toneDp=dp;
    for(int j=0;j<5;j++){
      tap(board,280,h*7/8);layout(root);
      int idx=ZhuyinEngine.TONES.indexOf(Local.input.charAt(2));
      TextView selected=(TextView)rail.column.getChildAt(idx);
      assertTrue(selected.isSelected());
      assertEquals(Local.dp(host,dp),selected.getTextSize(),0.1);
      assertTrue(selected.getLayout().getHeight()<=selected.getHeight());
      assertTrue(selected.getLayout().getLineWidth(0)<=selected.getWidth()-selected.getPaddingLeft()-selected.getPaddingRight());
      assertTrue(selected.getTop()>=rail.getScrollY());
      assertTrue(selected.getBottom()<=rail.getScrollY()+rail.getHeight());
    }
  }
  Pulse.load(host);
  // ㄐㄧ has no light tone in the bundled dictionary; it must not be selectable.
  begin(s,editor,"");digits(board,"22");Local.chooseReading("ㄐㄧ");
  shadowOf(Looper.getMainLooper()).idle();layout(root);
  assertEquals("ˉˊˇˋ",Local.toneOptions);assertEquals(4,rail.column.getChildCount());
  for(int i=0;i<4;i++){
   TextView tone=(TextView)rail.column.getChildAt(i);
   assertTrue(tone instanceof ReadingRail.ToneView);
   assertEquals(Local.toneOptions.substring(i,i+1),tone.getText().toString());
   assertTrue(Math.abs(((ReadingRail.ToneView)tone).inkShift())<tone.getHeight());
  }
  Local.setTone('ˋ');Local.nextTone();assertEquals("ㄐㄧˉ",Local.input);
  Local.setTone('˙');assertEquals("ㄐㄧˉ",Local.input);
  shadowOf(Looper.getMainLooper()).idle();save(root,"filtered-tones");
  System.out.println("V30.9: valid tone rows only, skip invalid light tone, centered tone view, ABC and 中 labels OK");
  Pulse.load(host);
  System.out.println("V29.2: ABC cycle, manual continuation, selected tone visible at 16/22/26/36 dp OK");
  s.onFinishInputView(true);
  new308(s,editor,board,root);
  new310(s,editor,board);
  protections(s,editor,board,root);
  cursorModes(s,editor,board,root);
  pendingCursorSwipe(s,editor,board,root);
  s.info.inputType=InputType.TYPE_CLASS_NUMBER;
  s.onStartInputView(s.info,false);assertEquals(PanelMode.DIGITS,Local.mode);
  s.onFinishInputView(true);
  s.info.inputType=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
  s.onStartInputView(s.info,false);assertEquals(PanelMode.ENGLISH,Local.mode);
  s.onFinishInputView(true);s.onDestroy();
 }
}
