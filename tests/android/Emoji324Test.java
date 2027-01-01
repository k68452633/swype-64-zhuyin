package tw.nine;
import android.app.*;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.view.inputmethod.*;
import java.io.*;
import java.util.*;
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
public class Emoji324Test{
 static View text(View v,String label){
  if(v instanceof TextView&&label.contentEquals(((TextView)v).getText()))return v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View found=text(g.getChildAt(i),label);if(found!=null)return found;}}
  return null;
 }
 static View smile(View v){
  if("Emoji，長按拖曳選擇".contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View found=smile(g.getChildAt(i));if(found!=null)return found;}}
  return null;
 }
 static void send(View panel,long at,int action,float x,float y){
  int[] pos=new int[2];panel.getLocationOnScreen(pos);
  MotionEvent m=MotionEvent.obtain(at,SystemClock.uptimeMillis(),action,x,y,0);
  m.offsetLocation(-pos[0],-pos[1]);panel.dispatchTouchEvent(m);m.recycle();
 }
 static long start(View panel,View key){
  int[] xy=new int[2];key.getLocationOnScreen(xy);long at=SystemClock.uptimeMillis();
  send(panel,at,MotionEvent.ACTION_DOWN,xy[0]+key.getWidth()/2f,xy[1]+key.getHeight()/2f);
  return at;
 }
 static EmojiGesture hold(View panel,View key){
  start(panel,key);shadowOf(Looper.getMainLooper()).idleFor(Tap.HOLD+100,java.util.concurrent.TimeUnit.MILLISECONDS);
  EmojiGesture g=EmojiGesture.active;assertNotNull(g);assertNotNull(g.popup);assertTrue(g.popup.isShowing());
  assertEquals(3,g.grid.getChildCount());for(int i=0;i<3;i++)assertEquals(5,((LinearLayout)g.grid.getChildAt(i)).getChildCount());
  assertEquals(Color.TRANSPARENT,((ColorDrawable)g.popup.getBackground()).getColor());
  assertNull(g.grid.getBackground());
  for(TextView cell:g.cells){
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)cell.getLayoutParams();
   assertEquals(Local.dp(g.key.getContext(),4),lp.leftMargin+lp.rightMargin);
   assertEquals(Local.dp(g.key.getContext(),4),lp.topMargin+lp.bottomMargin);
   assertEquals(g.cellW,lp.width+lp.leftMargin+lp.rightMargin);
   assertEquals(g.cellH,lp.height+lp.topMargin+lp.bottomMargin);
   assertFalse(cell.isSelected());
  }
  return g;
 }
 static void release(View panel,EmojiGesture g,int i){
  int[] xy=new int[2];g.grid.getLocationOnScreen(xy);
  int x=(g.grid.getWidth()>0?xy[0]:g.left)+(i%5)*g.cellW+g.cellW/2;
  int y=(g.grid.getHeight()>0?xy[1]:g.top)+(i/5)*g.cellH+g.cellH/2;
  send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,x,y);
  assertEquals(i,g.selected);
  for(int j=0;j<g.cells.length;j++){
   assertEquals(j==i,g.cells[j].isSelected());
   assertEquals(j==i?0xff009853:Theme.popupBg(g.key.getContext()),((GradientDrawable)g.cells[j].getBackground()).getColor().getDefaultColor());
  }
  send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,x,y);
  assertNull(EmojiGesture.active);
 }
 @Test public void testEmoji()throws Exception{
  for(String valid:new String[]{"😀","🇹🇼","👨‍👩‍👧‍👦","👍🏽","❤️","1️⃣","🏳️‍🌈","🫠"})assertTrue(valid,EmojiPrefs.valid(valid));
  for(String invalid:new String[]{"","abc","1","😀😀","😀a","😀 😀","🏽","🇹","😀‍","😀́","\n"})assertFalse(invalid,EmojiPrefs.valid(invalid));
  for(int i=0;i<15;i++)assertEquals(i,EmojiGesture.slot(100+(i%5)*50+25,200+(i/5)*49+24,100,200,50,49));
  assertEquals(-1,EmojiGesture.slot(99,200,100,200,50,49));assertEquals(-1,EmojiGesture.slot(350,200,100,200,50,49));
  assertEquals(0,EmojiGesture.extendedSlot(75,180,100,200,50,49,350));
  assertEquals(4,EmojiGesture.extendedSlot(375,180,100,200,50,49,350));
  assertEquals(10,EmojiGesture.extendedSlot(75,366,100,200,50,49,350));
  assertEquals(14,EmojiGesture.extendedSlot(375,366,100,200,50,49,350));
  assertEquals(-1,EmojiGesture.extendedSlot(49,200,100,200,50,49,350));
  assertEquals(-1,EmojiGesture.extendedSlot(100,450,100,200,50,49,350));
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  assertArrayEquals(EmojiPrefs.DEFAULT,EmojiPrefs.values(host));
  // Simulate an installed eight-slot version with no new keys yet.
  android.content.SharedPreferences prefs=host.getSharedPreferences(EmojiPrefs.PREF,0);
  prefs.edit().putString("slot0","😎").commit();
  assertEquals("😎",EmojiPrefs.values(host)[0]);assertEquals(EmojiPrefs.DEFAULT[14],EmojiPrefs.values(host)[14]);
  prefs.edit().remove("slot0").commit();
  Options options=Robolectric.buildActivity(Options.class).setup().get();
  View edit=text(options.getWindow().getDecorView(),"編輯常用 Emoji");assertNotNull(edit);edit.performClick();
  AlertDialog dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  ArrayList<EditText> fields=new ArrayList<>();AndroidBoardTest.findEdits(dialog.getWindow().getDecorView(),fields);assertEquals(15,fields.size());
  String[] custom={"🇹🇼","👨‍👩‍👧‍👦","👍🏽","❤️","1️⃣","🫠","🏳️‍🌈","🥳","😍","🤗","🙃","😎","🤩","👏","💯"};
  fields.get(0).setText("😀😀");dialog.getButton(-1).performClick();assertTrue(dialog.isShowing());assertArrayEquals(EmojiPrefs.DEFAULT,EmojiPrefs.values(host));
  for(int i=0;i<15;i++)fields.get(i).setText(custom[i]);
  dialog.getButton(-1).performClick();assertArrayEquals(custom,EmojiPrefs.values(host));
  // Drag order is a draft until saved; the four launchers use that same order.
  edit.performClick();dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  text(dialog.getWindow().getDecorView(),"拖曳排序").performClick();
  shadowOf(Looper.getMainLooper()).idleFor(50,java.util.concurrent.TimeUnit.MILLISECONDS);
  MarkDrag sort=V331Test.find(dialog.getWindow().getDecorView());assertTrue(sort.emoji);assertTrue(sort.isShown());assertEquals(15,sort.cells.size());
  sort.measure(AndroidBoardTest.exact(900),AndroidBoardTest.exact(Local.dp(host,180)));sort.layout(0,0,900,Local.dp(host,180));
  float sx=sort.centerX(0),sy=sort.centerY(0),tx=sort.centerX(7),ty=sort.centerY(7);
  long dr=V331Test.hold(sort,sx,sy);assertNotNull(sort.floating);
  V331Test.event(sort,dr,MotionEvent.ACTION_MOVE,tx,ty);assertEquals(7,sort.selected);
  V331Test.event(sort,dr,MotionEvent.ACTION_UP,tx,ty);
  ArrayList<String> moved=new ArrayList<>(Arrays.asList(custom));Marks.move(moved,0,7);
  assertEquals(moved,sort.order);assertArrayEquals(custom,EmojiPrefs.values(host));
  text(dialog.getWindow().getDecorView(),"編輯表情").performClick();
  fields.clear();AndroidBoardTest.findEdits(dialog.getWindow().getDecorView(),fields);
  for(int i=0;i<15;i++)assertEquals(moved.get(i),fields.get(i).getText().toString());
  dialog.getButton(-1).performClick();custom=moved.toArray(new String[0]);assertArrayEquals(custom,EmojiPrefs.values(host));
  FullBackup.Data backup=FullBackup.capture(host);ByteArrayOutputStream out=new ByteArrayOutputStream();FullBackup.write(out,backup);
  assertEquals(6,java.nio.ByteBuffer.wrap(out.toByteArray()).getInt(4));
  FullBackup.Data decoded=FullBackup.read(new ByteArrayInputStream(out.toByteArray()));assertArrayEquals(custom,decoded.emoji);
  EmojiPrefs.restore(host,EmojiPrefs.DEFAULT);FullBackup.restore(host,decoded);assertArrayEquals(custom,EmojiPrefs.values(host));
  FullBackup.Data v4=new FullBackup.Data(backup.words,backup.history,backup.learning,backup.ints,backup.flags,backup.cursor,backup.marks,backup.phrases,backup.aliases,backup.clips,backup.fonts,backup.autoEnabled,backup.auto,backup.toneTolerance);
  out.reset();FullBackup.write(out,v4);FullBackup.restore(host,FullBackup.read(new ByteArrayInputStream(out.toByteArray())));assertArrayEquals(custom,EmojiPrefs.values(host));
  String[] oldEight=Arrays.copyOf(custom,8);oldEight[0]="😂";
  FullBackup.Data v5=new FullBackup.Data(backup.words,backup.history,backup.learning,backup.ints,backup.flags,backup.cursor,backup.marks,backup.phrases,backup.aliases,backup.clips,backup.fonts,backup.autoEnabled,backup.auto,backup.toneTolerance,oldEight);
  out.reset();FullBackup.write(out,v5);assertEquals(5,java.nio.ByteBuffer.wrap(out.toByteArray()).getInt(4));
  FullBackup.Data oldDecoded=FullBackup.read(new ByteArrayInputStream(out.toByteArray()));assertArrayEquals(oldEight,oldDecoded.emoji);
  FullBackup.restore(host,oldDecoded);String[] merged=custom.clone();merged[0]="😂";assertArrayEquals(merged,EmojiPrefs.values(host));
  FullBackup.restore(host,decoded);assertArrayEquals(custom,EmojiPrefs.values(host));
  String[] words=new String[NumberPhrases.KEYS.length()];Arrays.fill(words,"");words[NumberPhrases.KEYS.indexOf('?')]="old";NumberPhrases.save(host,words);
  assertEquals("",NumberPhrases.value(NumberPhrases.values(host),"?"));
  AndroidBoardTest.Service service=Robolectric.buildService(AndroidBoardTest.Service.class).create().get();
  View root=service.onCreateInputView();host.setContentView(root);EditText editor=new EditText(host);
  AndroidBoardTest.begin(service,editor,"前");shadowOf(Looper.getMainLooper()).idle();
  Local.open((View)Bar.view,true,false);AndroidBoardTest.layout(root);
  LinearLayout panel=Local.panel;View key=smile(panel);assertNotNull(key);assertEquals(key,AndroidBoardTest.numberButton(panel,"☺"));
  assertTrue(((FrameLayout)key).getChildAt(0) instanceof ImageView);assertEquals(1,((FrameLayout)key).getChildCount());
  int[] xy=new int[2];key.getLocationOnScreen(xy);long at=start(panel,key);send(panel,at,MotionEvent.ACTION_UP,xy[0]+key.getWidth()/2f,xy[1]+key.getHeight()/2f);
  assertEquals("前",editor.getText().toString());
  for(int i=0;i<15;i++){
   EmojiGesture g=hold(panel,key);assertArrayEquals(custom,g.values);release(panel,g,i);
   assertEquals("前"+custom[i],editor.getText().toString());Local.delete();assertEquals("前",editor.getText().toString());
  }
  EmojiGesture g=hold(panel,key);
  send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,g.downX,g.downY);
  assertNull(EmojiGesture.active);assertEquals("前",editor.getText().toString());
  g=hold(panel,key);
  int[] pos=new int[2];g.grid.getLocationOnScreen(pos);
  int left=g.grid.getWidth()>0?pos[0]:g.left,top=g.grid.getHeight()>0?pos[1]:g.top;
  // Move entirely outside the popup: top-left, then bottom-right.
  send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,left+g.cellW/2,top-g.cellH/2);
  assertEquals(0,g.selected);assertTrue(g.cells[0].isSelected());
  int x=left+4*g.cellW+g.cellW/2,y=top+3*g.cellH+g.cellH/2;
  send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_MOVE,x,y);
  assertEquals(14,g.selected);assertFalse(g.cells[0].isSelected());assertTrue(g.cells[14].isSelected());
  send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,x,y);
  assertNull(EmojiGesture.active);assertEquals("前"+custom[14],editor.getText().toString());Local.delete();
  g=hold(panel,key);send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,-100,-100);assertNull(EmojiGesture.active);assertEquals("前",editor.getText().toString());
  g=hold(panel,key);send(panel,SystemClock.uptimeMillis(),MotionEvent.ACTION_CANCEL,0,0);assertNull(EmojiGesture.active);assertEquals("前",editor.getText().toString());
  // Switch to English symbols. Same icon and 15 saved choices.
  Local.open((View)Bar.view,false,false);Local.symbols();AndroidBoardTest.layout(root);panel=Local.panel;key=smile(panel);assertNotNull(key);
  for(int i=0;i<15;i++){g=hold(panel,key);assertArrayEquals(custom,g.values);release(panel,g,i);assertEquals("前"+custom[i],editor.getText().toString());Local.delete();}
  // English comma: original short tap, emoji hold, Z hyphen alternate.
  Local.dismiss();Local.open((View)Bar.view,false,false);AndroidBoardTest.layout(root);panel=Local.panel;
  FrameLayout comma=(FrameLayout)((LinearLayout)panel.getChildAt(3)).getChildAt(2);
  xy=new int[2];comma.getLocationOnScreen(xy);at=start(panel,comma);send(panel,at,MotionEvent.ACTION_UP,xy[0]+comma.getWidth()/2f,xy[1]+comma.getHeight()/2f);
  assertEquals("前,",editor.getText().toString());Local.delete();
  for(int i=0;i<15;i++){g=hold(panel,comma);assertArrayEquals(custom,g.values);release(panel,g,i);assertEquals("前"+custom[i],editor.getText().toString());Local.delete();}
  FrameLayout z=(FrameLayout)((LinearLayout)panel.getChildAt(2)).getChildAt(1);
  assertNotNull(text(z,"-"));assertTrue(z.performLongClick());assertEquals("前-",editor.getText().toString());Local.delete();
  Local.dismiss();AndroidBoardTest.layout(root);
  NineBoard board=(NineBoard)((FrameLayout)((LinearLayout)root).getChildAt(1)).getChildAt(0);
  View abc=board.emojiKey();
  for(int i=0;i<15;i++){g=hold(board,abc);assertArrayEquals(custom,g.values);release(board,g,i);assertEquals("前"+custom[i],editor.getText().toString());Local.delete();}
  Local.append("1");String draft=Local.input;assertFalse(draft.isEmpty());
  xy=new int[2];abc.getLocationOnScreen(xy);at=start(board,abc);shadowOf(Looper.getMainLooper()).idleFor(Tap.HOLD+100,java.util.concurrent.TimeUnit.MILLISECONDS);
  assertNull(EmojiGesture.active);send(board,at,MotionEvent.ACTION_UP,xy[0]+abc.getWidth()/2f,xy[1]+abc.getHeight()/2f);
  assertEquals(draft,Local.input);Local.clearComposition();
  at=start(board,abc);send(board,at,MotionEvent.ACTION_UP,xy[0]+abc.getWidth()/2f,xy[1]+abc.getHeight()/2f);AndroidBoardTest.layout(root);
  assertNotNull(Local.panel);
  Local.symbols();AndroidBoardTest.layout(root);panel=Local.panel;key=smile(panel);assertNotNull(key);
  hold(panel,key);service.onFinishInputView(true);assertNull(EmojiGesture.active);assertEquals("前",editor.getText().toString());
  System.out.println("V33.4 SDK "+Build.VERSION.SDK_INT+": 4 shared 15-cell popups, 60 drag selections, editor reorder, projected selection, green feedback, transparent gaps, short/cancel/stale, grapheme validation/deletion, retired question phrase, settings and v4/v5/v6 backup OK");
 }
}
