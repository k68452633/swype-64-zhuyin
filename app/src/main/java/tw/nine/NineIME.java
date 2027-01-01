package tw.nine;

import android.content.Context;
import android.content.ClipboardManager;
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
 private ClipboardManager clipboard;
 private final ClipboardManager.OnPrimaryClipChangedListener clipListener=()->observeClipboard(true);
 private void observeClipboard(boolean changed){
  if(active&&Bar.ime==this&&getCurrentInputConnection()==lastConnection&&ClipboardHistory.allowed(getCurrentInputEditorInfo()))
   if(ClipboardHistory.capture(this,clipboard,changed))ClipboardPanel.refresh();
 }
 private void startClipboard(){
  if(!ClipboardHistory.allowed(getCurrentInputEditorInfo())){stopClipboard();return;}
  if(clipboard==null)try{
   clipboard=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
   if(clipboard!=null)clipboard.addPrimaryClipChangedListener(clipListener);
  }catch(RuntimeException denied){clipboard=null;}
  observeClipboard(false);
 }
 private void stopClipboard(){
  if(clipboard!=null)try{clipboard.removePrimaryClipChangedListener(clipListener);}catch(RuntimeException ignored){}
  clipboard=null;ClipboardPanel.close();
 }

 private android.view.inputmethod.InputConnection lastConnection;
 private String lastPackage;
 private int lastField,lastType;
 @Override public void onCreate(){
  super.onCreate();Bar.ime=this;
 }
 @Override public boolean onEvaluateFullscreenMode(){return false;}
 private String viewFonts="";
 @Override public View onCreateInputView(){
  stopClipboard();
  if(Bar.ime==this){if(active)endView(Pulse.guardHide);else Local.finish();}
  active=false;Bar.ime=this;
  Pulse.load(this);viewFonts=Pulse.fontSignature();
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
 private boolean sameField(EditorInfo info,boolean restarting){
  return restarting&&active&&lastConnection==getCurrentInputConnection()&&info!=null
   &&info.packageName!=null&&info.packageName.equals(lastPackage)&&info.fieldId==lastField&&info.inputType==lastType;
 }
 private boolean switchGuard(EditorInfo info){
  return info!=null&&lastPackage!=null&&!lastPackage.equals(info.packageName)?Pulse.guardApp:Pulse.guardField;
 }
 @Override public void onStartInput(EditorInfo info,boolean restarting){
  // Some apps change input connections without a useful finish-view callback.
  // Handle the previous session before the framework starts the new one.
  if(active&&!sameField(info,restarting))endView(switchGuard(info));
  super.onStartInput(info,restarting);
 }
 @Override public void onWindowHidden(){
  if(active)endView(Pulse.guardHide);
  super.onWindowHidden();
 }
 @Override public void onStartInputView(EditorInfo info,boolean restarting){
  if(active&&!sameField(info,restarting))endView(switchGuard(info));
  super.onStartInputView(info,restarting);
  Pulse.load(this);
  if(content==null||Theme.dark(this)!=dark||!Pulse.fontSignature().equals(viewFonts))setInputView(onCreateInputView());
  Bar.ime=this;Bar.view=deck;
  Bar.current=(Bar)content.getChildAt(0);
  int h=height();
  if(deck.getLayoutParams().height!=h){deck.getLayoutParams().height=h;deck.requestLayout();}
  board.updateAction();
  if(sameField(info,restarting)){
   if(Local.mode==PanelMode.DIGITS)KeyPanel.refreshDigits(Local.panel,deck);
   startClipboard();Bar.refresh();Voice.resume();return;
  }
  if(active)endView(switchGuard(info));
  active=true;
  lastConnection=getCurrentInputConnection();
  lastPackage=info==null?null:info.packageName;
  lastField=info==null?0:info.fieldId;
  lastType=info==null?0:info.inputType;
  Tap.start(this);
  PanelMode m=initial(lastType);
  if(m!=PanelMode.ZHUYIN)Local.open(deck,m==PanelMode.DIGITS,false);
  if(info!=null)SelectAll.selection(info.initialSelStart,info.initialSelEnd,-1);
  startClipboard();Voice.resume();
 }
 boolean voiceEditorActive(){return active&&Local.enabled&&Bar.ime==this&&lastConnection!=null&&lastConnection==getCurrentInputConnection();}
 @Override public void onUpdateSelection(int oldStart,int oldEnd,int start,int end,int compStart,int compEnd){
  super.onUpdateSelection(oldStart,oldEnd,start,end,compStart,compEnd);
  if(active&&Bar.ime==this)Local.selection(oldStart,oldEnd,start,end,compStart,compEnd);
 }
 private void endView(boolean cancel){
  if(Bar.ime==this&&active){
   active=false;
   if(cancel&&!Local.input.isEmpty())Local.preview.cancel(getCurrentInputConnection(),lastConnection);
   stopClipboard();
   lastConnection=null;
   Local.finish();Local.enabled=false;
  }
 }
 @Override public boolean onKeyDown(int keyCode,KeyEvent event){
  if(keyCode==KeyEvent.KEYCODE_BACK&&ClipboardPanel.visible()){ClipboardPanel.close();Bar.refresh();return true;}
  if(ClipboardPanel.hardware(keyCode,event))return true;
  return super.onKeyDown(keyCode,event);
 }
 @Override public void onFinishInputView(boolean finishing){
  endView(finishing?Pulse.guardField:Pulse.guardHide);
  super.onFinishInputView(finishing);
 }
 @Override public void onFinishInput(){endView(Pulse.guardField);super.onFinishInput();}
 @Override public void onUnbindInput(){endView(Pulse.guardApp);super.onUnbindInput();}
 @Override public void onDestroy(){
  endView(Pulse.guardApp);stopClipboard();
  if(Bar.ime==this){Bar.view=null;Bar.current=null;Bar.ime=null;Voice.clear();}
  super.onDestroy();
 }
}
