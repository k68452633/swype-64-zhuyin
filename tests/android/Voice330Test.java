package tw.nine;
import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.inputmethod.*;
import android.widget.*;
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
public class Voice330Test {
 @Test public void directResultAndPicker()throws Exception{
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  AndroidBoardTest.Service s=Robolectric.buildService(AndroidBoardTest.Service.class).create().get();
  View root=s.onCreateInputView();host.setContentView(root);EditText editor=new EditText(host);editor.setId(1234);
  AndroidBoardTest.begin(s,editor,"原有文字");s.info.fieldId=1234;
  assertTrue(Voice.begin(s.info,s.ic));int ticket=Voice.serial;
  Voice.result(ticket,"語音輸入");assertEquals("原有文字語音輸入",editor.getText().toString());
  Voice.result(ticket,"重複");assertEquals("原有文字語音輸入",editor.getText().toString());assertFalse(Voice.ready());assertEquals(0,s.actions);
  assertTrue(Voice.begin(s.info,s.ic));ticket=Voice.serial;Voice.result(ticket,null);assertFalse(Voice.current(ticket));
  assertEquals("原有文字語音輸入",editor.getText().toString());
  assertTrue(Voice.begin(s.info,s.ic));ticket=Voice.serial;
  s.onFinishInputView(true);Voice.result(ticket,"返回後");assertEquals("原有文字語音輸入",editor.getText().toString());
  s.ic=editor.onCreateInputConnection(s.info);s.info.fieldId=1234;s.onStartInputView(s.info,false);
  assertEquals("原有文字語音輸入返回後",editor.getText().toString());
  assertFalse(Voice.current(ticket));
  assertTrue(Voice.begin(s.info,s.ic));ticket=Voice.serial;editor.setSelection(0);
  Voice.result(ticket,"不能插入");assertEquals("原有文字語音輸入返回後",editor.getText().toString());
  editor.setSelection(editor.length());assertTrue(Voice.begin(s.info,s.ic));ticket=Voice.serial;
  s.onFinishInputView(true);Voice.result(ticket,"錯誤欄位");
  EditText other=new EditText(host);other.setId(5678);s.info.fieldId=5678;AndroidBoardTest.begin(s,other,"其他");s.info.fieldId=5678;
  assertEquals("其他",other.getText().toString());assertFalse(Voice.current(ticket));
  other.setSelection(0,1);assertFalse(Voice.begin(s.info,s.ic));other.setSelection(other.length());
  Local.open((View)Bar.view,true,false);LinearLayout panel=Local.panel;
  FrameLayout toggle=AndroidBoardTest.numberButton(panel,"切換");toggle.performClick();
  assertSame(panel,Local.panel);assertEquals(PanelMode.DIGITS,Local.mode);
  assertEquals("其他",other.getText().toString());assertEquals(0,s.actions);
  System.out.println("V33.0 direct dictation, resumed connection, duplicate/cancel/moved cursor/wrong field protection, no auto-send, number picker mode OK");
 }
}
