package tw.nine;

import android.content.Context;
import android.content.SharedPreferences;

/** User-defined literal shortcuts. Stored locally, separate from learned words. */
final class NumberPhrases {
 static final String KEYS=",123.456?789*0#";
 private static final String PREF="nine-number-phrases";
 static String[] values(Context context){
  SharedPreferences prefs=context.getSharedPreferences(PREF,Context.MODE_PRIVATE);
  String[] result=new String[KEYS.length()];
  for(int i=0;i<result.length;i++)result[i]=prefs.getString(KEYS.substring(i,i+1),"");
  return result;
 }
 static String value(String[] values,String key){
  int index=key.length()==1?KEYS.indexOf(key):-1;
  return index<0?"":values[index];
 }
 static void save(Context context,String[] values){
  if(values.length!=KEYS.length())throw new IllegalArgumentException("shortcut count");
  SharedPreferences.Editor edit=context.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit();
  for(int i=0;i<values.length;i++){
   String key=KEYS.substring(i,i+1);
   if(values[i].isEmpty())edit.remove(key);
   else edit.putString(key,values[i]);
  }
  edit.apply();
 }
}
