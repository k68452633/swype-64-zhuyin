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
 static final String[] FONT_KEYS={"candidateSp","readingDp","markSp","keyScale"};
 static final int[] FONT_DEFAULT={23,12,17,100}, FONT_MIN={16,10,12,70}, FONT_MAX={36,24,28,140};
 static int candidateSp=23,readingDp=12,markSp=17,keyScale=100;
 static boolean autoPhrases=true,toneTolerance=true;
 static int scaledKey(int base){return Math.max(9,Math.round(base*keyScale/100f));}
 static String fontSignature(){return candidateSp+":"+readingDp+":"+markSp+":"+keyScale;}
 static int[] fontValues(){return new int[]{candidateSp,readingDp,markSp,keyScale};}
 static int level, theme;
 static boolean smart=true, undo=true, nextPrediction;
 static boolean guardEnter=true,guardField=true,guardHide=true,guardApp=true,keyboardPreview;
 static CursorMode cursorMode=CursorMode.FOLLOW;
 static void load(Context c){
  SharedPreferences p=c.getSharedPreferences(PREF,0);
  toneDp=Math.max(TONE_MIN,Math.min(TONE_MAX,p.getInt("toneDp",TONE_DEFAULT)));
  int[] f=FONT_DEFAULT.clone();
  for(int i=0;i<f.length;i++)f[i]=Math.max(FONT_MIN[i],Math.min(FONT_MAX[i],p.getInt(FONT_KEYS[i],FONT_DEFAULT[i])));
  candidateSp=f[0];readingDp=f[1];markSp=f[2];keyScale=f[3];
  autoPhrases=p.getBoolean("autoPhrases",true);
  toneTolerance=p.getBoolean("toneTolerance",true);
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
