package tw.nine;
import android.content.Context;
import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.Toast;

/** One toolbar per current IME window. No plugin or vendor service. */
final class Bar extends LinearLayout {
 static InputMethodService ime;
 static View view;
 static Bar current;
 final boolean zh=true;
 Bar(Context context){
  super(context);
  setOrientation(HORIZONTAL);setBaselineAligned(false);
  setLayoutDirection(LAYOUT_DIRECTION_LTR);
  setBackgroundColor(Theme.barBg(context));
 }
 static void refresh(){
  Bar b=current;
  if(b!=null&&ime!=null){b.removeAllViews();Local.render(b);}
  if(view instanceof android.widget.FrameLayout){
   android.widget.FrameLayout host=(android.widget.FrameLayout)view;
   if(host.getChildCount()>0&&host.getChildAt(0) instanceof NineBoard)((NineBoard)host.getChildAt(0)).refreshAction();
  }
 }
 static android.widget.ImageButton icon(Bar b,String name,String label,int width,Runnable click){
  Context c=b.getContext();
  android.widget.ImageButton v=new android.widget.ImageButton(c);
  v.setContentDescription(label);
  v.setImageDrawable(KeyPanel.art(c,"tool_"+name));
  Theme.tint(v);
  v.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
  KeyPanel.feedback(v,width==0?Theme.barBg(c):Theme.undoBg(c));
  v.setPadding(0,0,0,0);v.setOnClickListener(x->click.run());
  b.addView(v,new LayoutParams(width==0?0:Local.dp(c,width),-1,width==0?1:0));return v;
 }
 static void settings(){
  if(ime==null)return;
  ime.startActivity(new android.content.Intent(ime,Options.class).addFlags(
   android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP));
 }
 static void picker(){
  if(ime==null)return;
  InputMethodManager manager=(InputMethodManager)ime.getSystemService(Context.INPUT_METHOD_SERVICE);
  if(manager!=null)manager.showInputMethodPicker();
 }
 static void toast(String message){
  if(ime!=null)Toast.makeText(ime,message,Toast.LENGTH_SHORT).show();
 }
}
