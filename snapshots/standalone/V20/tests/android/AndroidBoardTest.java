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
 static void save(View root,String stage)throws Exception{
  layout(root);
  android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(root.getWidth(),root.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
  root.draw(new android.graphics.Canvas(b));
  try(FileOutputStream out=new FileOutputStream(stage+Build.VERSION.SDK_INT+".png")){
   b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);
  }
 }
 @Test public void keyboard()throws Exception{
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  assertNotNull(Robolectric.buildActivity(DictionaryActivity.class).setup().get());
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
  assertEquals(5,Bar.current.getChildCount());
  assertEquals("貼上",((TextView)Bar.current.getChildAt(0)).getText());
  assertTrue(Bar.current.getChildAt(0).getWidth()>0);
  save(root,"zh");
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
  s.info.inputType=InputType.TYPE_CLASS_NUMBER;
  s.onStartInputView(s.info,false);assertEquals(PanelMode.DIGITS,Local.mode);
  s.onFinishInputView(true);
  s.info.inputType=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
  s.onStartInputView(s.info,false);assertEquals(PanelMode.ENGLISH,Local.mode);
  s.onFinishInputView(true);s.onDestroy();
 }
}
