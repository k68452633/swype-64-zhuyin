package tw.nine;
import android.content.Context;
import android.content.SharedPreferences;
import android.icu.lang.UCharacter;
import android.icu.lang.UProperty;

/** Fifteen complete Unicode emoji, shared by all four shortcut keys. */
final class EmojiPrefs {
 static final int COLS=5, ROWS=3, COUNT=COLS*ROWS, LEGACY_COUNT=8, MAX_BYTES=256;
 static final String PREF="nine-emoji";
 static final String[] DEFAULT={"😂","🤣","🥰","👍","❤️","😭","🤔","🙏","😍","😊","😅","😎","😢","🔥","🎉"};
 static boolean valid(String value){
  if(value==null||value.isEmpty()||value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>MAX_BYTES
    ||Grapheme.length(value)!=value.length())return false;
  int first=value.codePointAt(0);
  if(!UCharacter.hasBinaryProperty(first,UProperty.EMOJI)
     ||UCharacter.hasBinaryProperty(first,UProperty.EMOJI_MODIFIER))return false;
  if(first=='#'||first=='*'||first>='0'&&first<='9')
   return value.equals(new String(Character.toChars(first))+"\ufe0f\u20e3")||value.equals(new String(Character.toChars(first))+"\u20e3");
  if(first>=0x1f1e6&&first<=0x1f1ff)
   return value.codePointCount(0,value.length())==2&&value.codePointAt(Character.charCount(first))>=0x1f1e6&&value.codePointAt(Character.charCount(first))<=0x1f1ff;
  for(int i=Character.charCount(first);i<value.length();){
   int cp=value.codePointAt(i);i+=Character.charCount(cp);
   if(cp==0x200d||cp==0xfe0f||cp>=0xe0020&&cp<=0xe007f||UCharacter.hasBinaryProperty(cp,UProperty.EMOJI_MODIFIER))continue;
   if(!UCharacter.hasBinaryProperty(cp,UProperty.EMOJI)||cp<128)return false;
  }
  // Reject an unfinished joiner or tag sequence.
  int last=value.codePointBefore(value.length());
  if(last==0x200d||last>=0xe0020&&last<0xe007f)return false;
  return true;
 }
 static boolean valid(String[] values){
  return values!=null&&values.length==COUNT&&validBackup(values);
 }
 static boolean validBackup(String[] values){
  if(values==null||(values.length!=COUNT&&values.length!=LEGACY_COUNT))return false;
  for(String s:values)if(!valid(s))return false;
  return true;
 }
 static String[] values(Context c){
  SharedPreferences p=c.getSharedPreferences(PREF,0);String[] v=DEFAULT.clone();
  for(int i=0;i<COUNT;i++){String s=p.getString("slot"+i,v[i]);if(valid(s))v[i]=s;}
  return v;
 }
 static boolean restoreBackup(Context c,String[] v){
  if(!validBackup(v))return false;
  String[] merged=values(c);System.arraycopy(v,0,merged,0,v.length);
  return restore(c,merged);
 }
 static boolean restore(Context c,String[] v){
  if(!valid(v))return false;
  SharedPreferences.Editor e=c.getSharedPreferences(PREF,0).edit();
  for(int i=0;i<COUNT;i++)e.putString("slot"+i,v[i]);
  return e.commit();
 }
}
