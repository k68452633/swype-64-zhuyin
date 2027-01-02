package tw.nine;

import android.content.Context;
import android.content.res.Configuration;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

public class NineIME extends InputMethodService {
 private LinearLayout content;
 private NineBoard board;
 private FrameLayout deck;
 private boolean active,dark;
 private android.view.inputmethod.InputConnection lastConnection;
 private String lastPackage;
 private int lastField,lastType;
 @Override public void onCreate(){
  super.onCreate();Bar.ime=this;
 }
 @Override public boolean onEvaluateFullscreenMode(){return false;}
 @Override public View onCreateInputView(){
  if(Bar.ime==this)Local.finish();
  active=false;Bar.ime=this;
  Pulse.load(this);
  dark=Theme.dark(this);
  content=new Pulse.Root(this);
  content.setOrientation(LinearLayout.VERTICAL);
  content.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  content.setBackgroundColor(Theme.barBg(this));
  content.setBaselineAligned(false);
  Bar bar=new Bar(this);
  content.addView(bar,new LinearLayout.LayoutParams(-1,Local.dp(this,42)));
  deck=new FrameLayout(this);
  deck.setMotionEventSplittingEnabled(false);
  board=new NineBoard(this);
  deck.addView(board,new FrameLayout.LayoutParams(-1,-1));
  content.addView(deck,new LinearLayout.LayoutParams(-1,height()));
  Bar.current=bar;Bar.view=deck;
  Local.enabled=true;Bar.refresh();
  return content;
 }
 private int height(){
  DisplayMetrics dm=getResources().getDisplayMetrics();
  boolean wide=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
  return Geometry.height(dm.heightPixels,dm.density,wide,
   getSharedPreferences("nine-display",Context.MODE_PRIVATE).getInt("height",100));
 }
 static PanelMode initial(int type){
  int kind=type&InputType.TYPE_MASK_CLASS,v=type&InputType.TYPE_MASK_VARIATION;
  if(kind==InputType.TYPE_CLASS_NUMBER||kind==InputType.TYPE_CLASS_PHONE||
    kind==InputType.TYPE_CLASS_DATETIME)return PanelMode.DIGITS;
  if(kind==InputType.TYPE_CLASS_TEXT&&(!Preedit.allowed(type)||v==InputType.TYPE_TEXT_VARIATION_URI||
    v==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||v==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS))
   return PanelMode.ENGLISH;
  return PanelMode.ZHUYIN;
 }
 @Override public void onStartInputView(EditorInfo info,boolean restarting){
  super.onStartInputView(info,restarting);
  Pulse.load(this);
  if(content==null||Theme.dark(this)!=dark)setInputView(onCreateInputView());
  Bar.ime=this;Bar.view=deck;
  Bar.current=(Bar)content.getChildAt(0);
  int h=height();
  if(deck.getLayoutParams().height!=h){deck.getLayoutParams().height=h;deck.requestLayout();}
  board.updateAction();
  if(restarting&&active&&lastConnection==getCurrentInputConnection()&&info!=null&&info.packageName!=null&&info.packageName.equals(lastPackage)
    &&info.fieldId==lastField&&info.inputType==lastType){
   if(Local.mode==PanelMode.DIGITS)KeyPanel.refreshDigits(Local.panel,deck);
   Bar.refresh();return;
  }
  if(active)endView(info!=null&&lastPackage!=null&&!lastPackage.equals(info.packageName)
     ?Pulse.guardApp:Pulse.guardField);
  active=true;
  lastConnection=getCurrentInputConnection();
  lastPackage=info==null?null:info.packageName;
  lastField=info==null?0:info.fieldId;
  lastType=info==null?0:info.inputType;
  Tap.start(this);
  PanelMode m=initial(lastType);
  if(m!=PanelMode.ZHUYIN)Local.open(deck,m==PanelMode.DIGITS,false);
  if(info!=null)SelectAll.selection(info.initialSelStart,info.initialSelEnd,-1);
 }
 @Override public void onUpdateSelection(int oldStart,int oldEnd,int start,int end,int compStart,int compEnd){
  super.onUpdateSelection(oldStart,oldEnd,start,end,compStart,compEnd);
  if(active&&Bar.ime==this)Local.selection(oldStart,oldEnd,start,end,compStart,compEnd);
 }
 private void endView(boolean cancel){
  if(Bar.ime==this&&active){
   active=false;
   if(cancel&&!Local.input.isEmpty())Local.preview.cancel(getCurrentInputConnection());
   lastConnection=null;
   Local.finish();Local.enabled=false;
  }
 }
 @Override public void onFinishInputView(boolean finishing){
  endView(finishing?Pulse.guardField:Pulse.guardHide);
  super.onFinishInputView(finishing);
 }
 @Override public void onFinishInput(){endView(Pulse.guardField);super.onFinishInput();}
 @Override public void onUnbindInput(){endView(Pulse.guardApp);super.onUnbindInput();}
 @Override public void onDestroy(){
  endView(Pulse.guardApp);
  if(Bar.ime==this){Bar.view=null;Bar.current=null;Bar.ime=null;Voice.clear();}
  super.onDestroy();
 }
}
