package tw.nine;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;
import android.widget.TextView;

// Use the bundled glyphs only in the keyboard's display. Keep the editor,
// ranking, reading and TSV files on the original Unicode strings.
final class HanDisplay {
 private static final Typeface[] fonts=new Typeface[2];
 private static final boolean[] tried=new boolean[2];
 static int group(int cp){
  if(cp>=0x20000&&cp<=0x2ffff)return 1;
  if((cp>=0x3400&&cp<0x4e00)||(cp>=0x9fa6&&cp<=0x9fff)||(cp>=0xf900&&cp<=0xfaff))return 0;
  return -1;
 }
 private static synchronized Typeface face(Context c,int i){
  if(!tried[i]){
   tried[i]=true;
   try{fonts[i]=Typeface.createFromAsset(c.getAssets(),i==0?"nine-han-A.ttf":"nine-han-B.ttf");}
   catch(RuntimeException ignored){}
  }
  return fonts[i];
 }
 static void warm(Context c){face(c,1);face(c,0);}
 static CharSequence format(TextView view,String text){
  SpannableString styled=null;
  for(int start=0,end;start<text.length();start=end){
   int cp=text.codePointAt(start);
   end=start+Character.charCount(cp);
   int g=group(cp);if(g<0)continue;
   if(g==0&&view.getPaint().hasGlyph(text.substring(start,end)))continue;
   Typeface type=face(view.getContext(),g);
   if(type==null)continue;
   if(styled==null)styled=new SpannableString(text);
   styled.setSpan(new Glyph(type),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  }
  return styled==null?text:styled;
 }
 private static final class Glyph extends MetricAffectingSpan {
  final Typeface type;
  Glyph(Typeface t){type=t;}
  public void updateMeasureState(TextPaint paint){paint.setTypeface(type);}
  public void updateDrawState(TextPaint paint){paint.setTypeface(type);}
 }
}
