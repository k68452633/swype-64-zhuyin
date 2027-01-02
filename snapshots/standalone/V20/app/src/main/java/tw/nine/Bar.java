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
  setBackgroundColor(0xffeaeaea);
 }
 static void refresh(){
  Bar b=current;
  if(b!=null&&ime!=null){b.removeAllViews();Local.render(b);}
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
