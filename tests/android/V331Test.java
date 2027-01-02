package tw.nine;
import android.app.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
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
public class V331Test{
 static void event(View v,long at,int action,float x,float y){
  MotionEvent e=MotionEvent.obtain(at,SystemClock.uptimeMillis(),action,x,y,0);v.dispatchTouchEvent(e);e.recycle();
 }
 static long hold(View v,float x,float y){
  long at=SystemClock.uptimeMillis();event(v,at,MotionEvent.ACTION_DOWN,x,y);
  assertEquals(280,MarkDrag.HOLD);
  shadowOf(Looper.getMainLooper()).idleFor(MarkDrag.HOLD-1,TimeUnit.MILLISECONDS);
  MarkDrag mark=find(v);assertNotNull(mark);assertFalse(mark.dragging);
  shadowOf(Looper.getMainLooper()).idleFor(1,TimeUnit.MILLISECONDS);assertTrue(mark.dragging);return at;
 }
 static MarkDrag find(View v){
  if(v instanceof MarkDrag)return (MarkDrag)v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){MarkDrag found=find(g.getChildAt(i));if(found!=null)return found;}}
  return null;
 }
 static void space(NineBoard b){AndroidBoardTest.tap(b,Geometry.x(b.getWidth(),3)+10,b.getHeight()*7/8);}
 @Test public void editsAndGestures()throws Exception{
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  AndroidBoardTest.Service service=Robolectric.buildService(AndroidBoardTest.Service.class).create().get();
  View root=service.onCreateInputView();host.setContentView(root);EditText editor=new EditText(host);
  AndroidBoardTest.begin(service,editor,"中文");AndroidBoardTest.layout(root);
  NineBoard board=(NineBoard)((FrameLayout)((LinearLayout)root).getChildAt(1)).getChildAt(0);
  space(board);assertEquals("中文 ",editor.getText().toString());space(board);assertEquals("中文。",editor.getText().toString());
  AndroidBoardTest.begin(service,editor,"英文ABC");space(board);space(board);assertEquals("英文ABC  ",editor.getText().toString());
  AndroidBoardTest.begin(service,editor,"123");space(board);space(board);assertEquals("123  ",editor.getText().toString());
  AndroidBoardTest.begin(service,editor,"中文");space(board);shadowOf(Looper.getMainLooper()).idleFor(DoubleSpace.WINDOW+1,TimeUnit.MILLISECONDS);space(board);assertEquals("中文  ",editor.getText().toString());
  AndroidBoardTest.begin(service,editor,"中文");space(board);editor.setSelection(0);space(board);assertEquals(" 中文 ",editor.getText().toString());
  AndroidBoardTest.begin(service,editor,"中文");space(board);Local.delete();space(board);assertEquals("中文 ",editor.getText().toString());
  AndroidBoardTest.begin(service,editor,"前");service.info.imeOptions=EditorInfo.IME_ACTION_GO;board.updateAction();
  TextView zh=(TextView)((FrameLayout)board.getChildAt(board.getChildCount()-1)).getChildAt(0);
  Local.open((View)Bar.view,true,false);TextView num=(TextView)AndroidBoardTest.numberButton(Local.panel,"enter").getChildAt(0);
  LinearLayout bottom=(LinearLayout)Local.panel.getChildAt(3);
  assertEquals(5,bottom.getChildCount());assertEquals(23f,((LinearLayout.LayoutParams)AndroidBoardTest.numberButton(Local.panel,"中").getLayoutParams()).weight,0f);
  assertEquals("中",((TextView)((FrameLayout)bottom.getChildAt(0)).getChildAt(0)).getText().toString());
  assertEquals("%",((TextView)((FrameLayout)bottom.getChildAt(1)).getChildAt(0)).getText().toString());
  assertEquals(".",((TextView)((FrameLayout)bottom.getChildAt(3)).getChildAt(0)).getText().toString());
  assertEquals("前往",zh.getText().toString());assertEquals(zh.getAutoSizeMinTextSize(),num.getAutoSizeMinTextSize());assertEquals(zh.getAutoSizeMaxTextSize(),num.getAutoSizeMaxTextSize());
  Local.dismiss();AndroidBoardTest.layout(root);
  MarkDrag rail=find(board);assertNotNull(rail);assertTrue(rail.rail);assertEquals(39,rail.cells.size());
  List<String> old=Marks.load(host);int x=rail.getWidth()/2,y=rail.cells.get(0).getHeight()/2;
  AndroidBoardTest.tap(board,x,y);assertEquals("前"+old.get(0),editor.getText().toString());
  String unchanged=editor.getText().toString();
  long at=hold(board,x,y);assertTrue(rail.dragging);assertTrue(rail.cells.get(0).isSelected());
  assertNotNull(rail.floating);assertNotNull(rail.floatHost);assertNotNull(rail.floating.getParent());
  assertEquals(old.get(0),rail.floating.symbol);assertEquals(0,rail.cells.get(0).getCurrentTextColor());assertEquals(0,((android.graphics.drawable.ColorDrawable)((android.graphics.drawable.StateListDrawable)rail.cells.get(0).getBackground()).getCurrent()).getColor());
  float initialY=rail.floating.getTranslationY();
  int dest=rail.cells.get(2).getTop()+y;
  event(board,at,MotionEvent.ACTION_MOVE,x,dest);assertEquals(2,rail.selected);assertTrue(rail.floating.getTranslationY()>initialY);assertEquals(old.get(0),rail.floating.symbol);
  event(board,at,MotionEvent.ACTION_UP,x,dest);assertFalse(rail.dragging);assertNull(rail.floating);assertEquals(unchanged,editor.getText().toString());
  List<String> moved=new ArrayList<>(old);Marks.move(moved,0,2);assertEquals(moved,Marks.load(host));
  // Cancel does not persist a reorder.
  at=hold(board,x,y);assertTrue(rail.dragging);event(board,at,MotionEvent.ACTION_MOVE,x,dest);event(board,at,MotionEvent.ACTION_CANCEL,x,dest);
  assertEquals(moved,Marks.load(host));assertEquals(moved,rail.order);assertNull(rail.floating);
  // Edge autoscroll while keeping original gesture.
  at=hold(board,x,y);event(board,at,MotionEvent.ACTION_MOVE,x,rail.getHeight()-2);
  shadowOf(Looper.getMainLooper()).idleFor(400,TimeUnit.MILLISECONDS);assertTrue(rail.getScrollY()>0);assertTrue(rail.selected>=3);
  event(board,at,MotionEvent.ACTION_UP,x,rail.getHeight()-2);assertEquals(unchanged,editor.getText().toString());
  List<String> fromRail=Marks.load(host);
  Options options=Robolectric.buildActivity(Options.class).setup().get();
  View settings=Emoji324Test.text(options.getWindow().getDecorView(),"標點符號排序");assertNotNull(settings);settings.performClick();
  AlertDialog dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  shadowOf(Looper.getMainLooper()).idleFor(50,TimeUnit.MILLISECONDS);
  MarkDrag grid=find(dialog.getWindow().getDecorView());assertNotNull(grid);assertTrue(grid.isAttachedToWindow());assertEquals(39,grid.cells.size());assertEquals(fromRail,grid.order);
  grid.measure(AndroidBoardTest.exact(900),AndroidBoardTest.exact(Local.dp(host,340)));grid.layout(0,0,900,Local.dp(host,340));
  TextView first=grid.cells.get(0),last=grid.cells.get(17);
  View row=(View)last.getParent();int gx=(first.getLeft()+first.getRight())/2,gy=(first.getTop()+first.getBottom())/2;
  int tx=(last.getLeft()+last.getRight())/2,ty=row.getTop()+(last.getTop()+last.getBottom())/2;
  at=hold(grid,gx,gy);assertTrue(grid.dragging);assertNotNull(grid.floating);assertEquals(fromRail.get(0),grid.floating.symbol);assertEquals(0,((android.graphics.drawable.ColorDrawable)((android.graphics.drawable.StateListDrawable)grid.cells.get(0).getBackground()).getCurrent()).getColor());float fx=grid.floating.getTranslationX();
  event(grid,at,MotionEvent.ACTION_MOVE,tx,ty);assertEquals(17,grid.selected);assertTrue(grid.floating.getTranslationX()>fx);event(grid,at,MotionEvent.ACTION_UP,tx,ty);assertNull(grid.floating);
  List<String> expected=new ArrayList<>(fromRail);Marks.move(expected,0,17);assertEquals(expected,Marks.load(host));assertEquals(expected,rail.order);
  assertEquals(Marks.encode(expected),FullBackup.capture(host).marks);
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();assertEquals(Marks.defaults(host),Marks.load(host));
  assertEquals(Marks.defaults(host),rail.order);assertEquals(Marks.defaults(host),grid.order);
  System.out.println("V33.3: 280ms no-outline floating drag on both surfaces, expanded 中 key, double space guards, Enter text size, direct rail drag/cancel/autoscroll, 39-grid reorder/sync/reset/backup OK");
 }
}
