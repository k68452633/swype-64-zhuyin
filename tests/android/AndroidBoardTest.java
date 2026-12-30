package tw.nine;
import android.app.Activity;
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
 static void settings(Options options)throws Exception{
  ViewGroup window=options.findViewById(android.R.id.content);
  LinearLayout panel=(LinearLayout)((ScrollView)window.getChildAt(0)).getChildAt(0);
  panel.measure(exact(1080),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
  panel.layout(0,0,1080,panel.getMeasuredHeight());
  save(panel,"settings");
  assertTrue(Pulse.smart&&Pulse.undo&&Pulse.level==0);
  assertTrue(Pulse.guardEnter&&Pulse.guardField&&Pulse.guardHide&&Pulse.guardApp);
  assertFalse(Pulse.keyboardPreview);
  assertEquals(CursorMode.UNDO,Pulse.cursorMode);
  Button picker=null;
  for(int j=0;j<panel.getChildCount();j++){
   View v=panel.getChildAt(j);
   if(v instanceof Button&&CursorMode.UNDO.label.contentEquals(((Button)v).getText()))picker=(Button)v;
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
    if(label.contains("取消組字")||label.equals("Enter 防誤觸")){
     assertTrue(sw.isChecked());sw.performClick();Pulse.load(options);
     assertFalse(Pulse.guardEnter&&Pulse.guardField&&Pulse.guardHide&&Pulse.guardApp);
     sw.performClick();Pulse.load(options);
     assertTrue(Pulse.guardEnter&&Pulse.guardField&&Pulse.guardHide&&Pulse.guardApp);
     guards++;
    }
   }
  }
  assertEquals(4,guards);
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
  Local.enter();assertEquals(++actions,s.actions);assertEquals("你好",e.getText().toString());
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
  begin(s,e,"甲乙丙");e.setSelection(1);digits(board,"549");reportComposition(s,e);
  move(s,e,e.length(),e.length(),true);
  assertEquals("甲我是乙丙",value(e));assertEquals(e.length(),e.getSelectionEnd());
  View undo=Bar.current.getChildAt(0);assertEquals("復原自動選字",undo.getContentDescription());
  e.setText("甲改字乙丙");e.setSelection(e.length());undo.performClick();
  assertEquals("甲改字乙丙",value(e));
  s.onFinishInputView(true);
  begin(s,e,prefix);digits(board,"549");reportComposition(s,e);move(s,e,2,2,false);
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
  begin(s,e,prefix);digits(board,"549");reportComposition(s,e);
  old=e.length();e.setSelection(2);s.ic.finishComposingText();
  s.onUpdateSelection(old,old,2,2,prefix.length(),old);
  assertEquals(prefix+"我是",value(e));assertEquals(2,e.getSelectionEnd());s.onFinishInputView(true);
  begin(s,e,prefix);digits(board,"549");reportComposition(s,e);
  Local.choices=java.util.Collections.singletonList(new ZhuyinEngine.Choice("我","ㄨㄛ",2));
  move(s,e,2,2,false);
  assertEquals(prefix,value(e));Bar.current.getChildAt(0).performClick();
  assertEquals("549",Local.input);assertEquals("你好"+preview+"\n",value(e));s.onFinishInputView(true);
  begin(s,e,prefix);Pulse.cursorMode=CursorMode.FOLLOW;digits(board,"549");reportComposition(s,e);
  move(s,e,0,2,false);assertEquals(prefix,value(e));
  Bar.current.getChildAt(0).performClick();assertEquals(prefix,value(e));
  move(s,e,1,1,false);Bar.current.getChildAt(0).performClick();assertEquals("你"+preview+"好\n",value(e));
  s.onFinishInputView(true);
  System.out.println("V29.5: queued span removal, prefix fallback and selection-safe restore OK");
  System.out.println("V29.5: lost span, offsets, changed text, expiry, selection, typing and field isolation OK");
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
  assertEquals("切換英文",toggle.createAccessibilityNodeInfo().getContentDescription());
  save(root,"zh");
  for(int index:new int[]{0,1,4,5}){
   ImageButton b=(ImageButton)Bar.current.getChildAt(index);
   assertEquals(180,b.getWidth());assertNotNull(b.getDrawable());
  }
  // Editor's standard select-all context menu action, not clipboard data.
  String sample="中文 Swype 123\n第二行 🐉";
  editor.setText(sample);
  for(int cursor:new int[]{0,3,sample.length()}){
   editor.setSelection(cursor);
   Bar.current.getChildAt(1).performClick();
   shadowOf(Looper.getMainLooper()).idle();
   assertEquals(sample,editor.getText().toString());
   assertEquals(0,editor.getSelectionStart());assertEquals(sample.length(),editor.getSelectionEnd());
  }
  editor.setText("");editor.setSelection(0);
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
  ((LinearLayout)keys.getChildAt(0)).getChildAt(0).performClick();
  assertEquals("你好，q",editor.getText().toString());
  ((LinearLayout)keys.getChildAt(3)).getChildAt(1).performClick();
  ((LinearLayout)keys.getChildAt(0)).getChildAt(0).performClick();
  assertEquals("你好，q1",editor.getText().toString());
  Local.dismiss();tap(board,60,h*7/8);assertEquals(PanelMode.DIGITS,Local.mode);
  save(root,"digits");
  KeyPanel.numberKey("7");Local.dismiss();assertEquals("你好，q17",editor.getText().toString());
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
  System.out.println("V29.2: 中En cycle, manual continuation, selected tone visible at 16/22/26/36 dp OK");
  s.onFinishInputView(true);
  protections(s,editor,board,root);
  cursorModes(s,editor,board,root);
  s.info.inputType=InputType.TYPE_CLASS_NUMBER;
  s.onStartInputView(s.info,false);assertEquals(PanelMode.DIGITS,Local.mode);
  s.onFinishInputView(true);
  s.info.inputType=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
  s.onStartInputView(s.info,false);assertEquals(PanelMode.ENGLISH,Local.mode);
  s.onFinishInputView(true);s.onDestroy();
 }
}
