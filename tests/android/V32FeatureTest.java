package tw.nine;
import android.app.Activity;
import android.os.Looper;
import android.view.*;
import android.widget.*;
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
public class V32FeatureTest {
 static void choose(String keys,String word){
  for(char c:keys.toCharArray())Local.append(String.valueOf(c));
  ZhuyinEngine.Choice choice=Local.engine.expandedForPick(Local.input,Local.choices).stream().filter(x->x.word().equals(word)).findFirst().orElseThrow(AssertionError::new);
  Local.select(choice);
 }
 static View desc(View root,String name){
  if(name.contentEquals(root.getContentDescription()==null?"":root.getContentDescription()))return root;
  if(root instanceof ViewGroup){ViewGroup group=(ViewGroup)root;for(int i=0;i<group.getChildCount();i++){View found=desc(group.getChildAt(i),name);if(found!=null)return found;}}
  return null;
 }
 @Test public void features()throws Exception{
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  DictionaryStore.get(host).replaceEntries(Arrays.asList(PersonalDictionary.entry("美股","ㄇㄟˇ ㄍㄨˇ"),PersonalDictionary.entry("@gmail.com","")));
  DictionaryActivity dict=Robolectric.buildActivity(DictionaryActivity.class).setup().get();
  java.lang.reflect.Field io=DictionaryActivity.class.getDeclaredField("IO");io.setAccessible(true);
  ((java.util.concurrent.ExecutorService)io.get(null)).submit(()->{}).get();
  shadowOf(Looper.getMainLooper()).idle();
  EditText search=(EditText)desc(dict.getWindow().getDecorView(),"搜尋個人詞典");
  java.lang.reflect.Field listField=DictionaryActivity.class.getDeclaredField("list");listField.setAccessible(true);
  ListView list=(ListView)listField.get(dict);
  assertEquals(2,list.getCount());search.setText("ㄇㄟ");assertEquals(1,list.getCount());
  search.setText("GMAIL");assertEquals(1,list.getCount());search.setText("不存在");assertEquals(0,list.getCount());
  Options options=Robolectric.buildActivity(Options.class).setup().get();
  SeekBar slider=(SeekBar)desc(options.getWindow().getDecorView(),"候選字大小");
  slider.setProgress(30);assertEquals(30,Pulse.candidateSp);
  assertEquals(30,FullBackup.capture(host).fonts[0]);
  slider.setProgress(23);
  EditText e=new EditText(host);
  AndroidBoardTest.Service service=Robolectric.buildService(AndroidBoardTest.Service.class).create().get();
  host.setContentView(service.onCreateInputView());
  AndroidBoardTest.begin(service,e,"");
  for(int i=0;i<500&&Local.engine==null;i++){Thread.sleep(20);shadowOf(Looper.getMainLooper()).idle();}
  assertNotNull(Local.engine);
  AutoPhrases store=AutoPhrases.get(host);
  PersonalDictionary.Entry phrase=PersonalDictionary.entry("你好","ㄋㄧˇ ㄏㄠˇ");
  for(int i=0;i<2;i++){
   AndroidBoardTest.begin(service,e,"");
   choose("72ˇ","你");choose("88ˇ","好");
   assertEquals("你好",e.getText().toString());assertEquals(i==1,store.active().contains(phrase));
  }
  assertTrue(store.active().contains(phrase));assertFalse(DictionaryStore.get(host).entries().contains(phrase));
  assertTrue(FullBackup.capture(host).auto.entries.containsKey(phrase));
  System.out.println("V32.0 real dictionary search, font slider, consecutive selections x2 and independent backup OK");
 }
}
