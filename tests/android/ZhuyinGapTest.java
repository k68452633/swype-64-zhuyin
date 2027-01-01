package tw.nine;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.*;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk={33,35},qualifiers="zh-rTW-w360dp-h840dp-xxhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class ZhuyinGapTest {
 static Bitmap cap(Drawable d,int w,int h){
  Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  Rect old=new Rect(d.getBounds());d.setBounds(0,0,w,h);
  d.draw(new Canvas(image));d.setBounds(old);return image;
 }
 static void same(View key,View number){
  for(boolean pressed:new boolean[]{false,true}){
   key.setPressed(pressed);number.setPressed(pressed);
   assertTrue(cap(key.getBackground(),240,180).sameAs(cap(number.getBackground(),240,180)));
  }
  key.setPressed(false);number.setPressed(false);
 }
 @Test public void matchingCapsAndHitBoxes()throws Exception{
  Activity host=Robolectric.buildActivity(Status.class).setup().get();
  AndroidBoardTest.Service service=Robolectric.buildService(AndroidBoardTest.Service.class).create().get();
  View root=service.onCreateInputView();host.setContentView(root);
  AndroidBoardTest.begin(service,new EditText(host),"");
  for(int theme:new int[]{Theme.LIGHT,Theme.DARK}){
   Pulse.theme=theme;
   NineBoard zh=new NineBoard(host);
   LinearLayout num=new LinearLayout(host);num.setOrientation(LinearLayout.VERTICAL);KeyPanel.digits(num);
   int n=1,w=1081,h=761;
   zh.measure(AndroidBoardTest.exact(w),AndroidBoardTest.exact(h));zh.layout(0,0,w,h);
   for(int i=0;i<Geometry.CODE.length;i++){
    int code=Geometry.CODE[i];if(code<0)continue;
    View v=zh.getChildAt(n++);
    boolean action=!(code>=48&&code<=57)&&code!=32;
    same(v,AndroidBoardTest.numberButton(num,action?"delete":"1"));
    int c=i%5,r=i/5;
    assertEquals(Geometry.x(w,c),v.getLeft());assertEquals(Geometry.x(w,c+1),v.getRight());
    assertEquals(Geometry.y(h,r),v.getTop());assertEquals(Geometry.y(h,r+1),v.getBottom());
    // Visual gaps remain part of the original touch cell.
    if(code>=48&&code<=57){
     assertEquals(code-48,zh.nineGroup(v.getLeft(),v.getTop()));
     assertEquals(code-48,zh.nineGroup(v.getRight()-1,v.getBottom()-1));
    }
   }
   View side=zh.getChildAt(0);
   assertEquals(6,Theme.nineGapX(host));assertEquals(7,Theme.nineGapY(host));
   Bitmap sample=cap(AndroidBoardTest.numberButton(num,"1").getBackground(),240,180);
   int transparentX=0,transparentY=0;
   for(int x=0;x<240;x++)if((sample.getPixel(x,90)>>>24)==0)transparentX++;
   for(int y=0;y<180;y++)if((sample.getPixel(120,y)>>>24)==0)transparentY++;
   assertEquals(6,transparentX);assertEquals(7,transparentY);
   TextView a=(TextView)((FrameLayout)zh.getChildAt(8)).getChildAt(0);
   TextView b=(TextView)AndroidBoardTest.numberButton(num,"切換").getChildAt(0);
   assertEquals("切換",a.getText().toString());assertEquals(a.getAutoSizeMinTextSize(),b.getAutoSizeMinTextSize());assertEquals(a.getAutoSizeMaxTextSize(),b.getAutoSizeMaxTextSize());
   assertEquals(Geometry.x(w,1),side.getWidth());assertEquals(Geometry.y(h,3),side.getHeight());
  }
  Pulse.theme=Theme.LIGHT;
  System.out.println("V33.0: matching number/Zhuyin normal and pressed backgrounds, light/dark, original geometry and boundary hit targets OK");
 }
}
