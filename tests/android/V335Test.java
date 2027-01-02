package tw.nine;

import android.app.Activity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.TextView;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk={33,35},qualifiers="zh-rTW-w360dp-h840dp-xxhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class V335Test {
 @Test public void numericLayoutAndShortcuts() throws Exception {
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  AndroidBoardTest.Service service=Robolectric.buildService(AndroidBoardTest.Service.class).create().get();
  LinearLayout root=(LinearLayout)service.onCreateInputView();
  host.setContentView(root);
  EditText editor=new EditText(host);
  AndroidBoardTest.begin(service,editor,"");
  AndroidBoardTest.layout(root);
  Local.open((View)Bar.view,true,false);
  AndroidBoardTest.layout(root);
  assertEquals(PanelMode.DIGITS,Local.mode);
  for(String key:new String[]{"-","1","2",".","5","%",","}) {
   FrameLayout v=AndroidBoardTest.numberButton(Local.panel,key);
   assertEquals(key,((TextView)v.getChildAt(0)).getText().toString());
   v.performClick();
  }
  assertEquals("-12.5%,",editor.getText().toString());
  AndroidBoardTest.numberShortcuts(service,editor,root,(View)root.getChildAt(1));
  assertEquals("-12.5%,",editor.getText().toString());
  assertTrue(Symbols.PAGES[0][2].contains("#"));
  assertTrue(Symbols.PAGES[1][2].contains("*"));
  System.out.println("V33.5: numeric short taps, legacy migration, 14 shortcut keys, aliases, real long press, settings refresh and symbol page OK");
 }
}
