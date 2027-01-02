package tw.nine;

import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;

final class Pulse {
 static final String PREF="nine-display";
 static final int[] MS={0,9,16,24}, POWER={0,55,118,202};
 static final int TONE_MIN=16, TONE_DEFAULT=26, TONE_MAX=36;
 static int toneDp=TONE_DEFAULT;
 static int level, theme;
 static boolean smart=true, undo=true, nextPrediction;
 static boolean guardEnter=true,guardField=true,guardHide=true,guardApp=true,keyboardPreview;
 static CursorMode cursorMode=CursorMode.FOLLOW;
 static void load(Context c){
  SharedPreferences p=c.getSharedPreferences(PREF,0);
  toneDp=Math.max(TONE_MIN,Math.min(TONE_MAX,p.getInt("toneDp",TONE_DEFAULT)));
  level=Math.max(0,Math.min(3,p.getInt("vibe",0)));
  theme=Math.max(0,Math.min(2,p.getInt("theme",0)));
  cursorMode=CursorMode.read(p.getString("cursorMode",null));
  guardEnter=p.getBoolean("guardEnter",true);
  guardField=p.getBoolean("guardField",true);
  guardHide=p.getBoolean("guardHide",true);
  guardApp=p.getBoolean("guardApp",true);
  keyboardPreview=p.getBoolean("keyboardPreview",false);
  smart=p.getBoolean("context",true);undo=p.getBoolean("undo",true);
  nextPrediction=p.getBoolean("nextPrediction",false);
 }
 @SuppressWarnings("deprecation")
 static void play(View v,int strength){
  if(strength<=0||strength>3)return;
  try{
   Context c=v.getContext();
   if(Settings.System.getInt(c.getContentResolver(),"haptic_feedback_enabled",1)==0)return;
   Vibrator vibrator=c.getSystemService(Vibrator.class);
   if(vibrator!=null&&vibrator.hasVibrator()){
    int amp=vibrator.hasAmplitudeControl()?POWER[strength]:VibrationEffect.DEFAULT_AMPLITUDE;
    android.media.AudioAttributes attrs=new android.media.AudioAttributes.Builder()
     .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
     .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    vibrator.vibrate(VibrationEffect.createOneShot(MS[strength],amp),attrs);
   }
  }catch(RuntimeException ignored){v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);}
 }
 static class Root extends android.widget.LinearLayout{
  Root(Context c){super(c);}
  @Override public boolean dispatchTouchEvent(MotionEvent e){
   int a=e.getActionMasked();
   if(level!=0&&(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN))play(this,level);
   return super.dispatchTouchEvent(e);
  }
 }
}
