package tw.nine;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Arrays;

/** Full output and optional short display names are stored separately. */
final class NumberPhrases {
 // Keep the original 15-slot wire/storage order for all backups and upgrades.
 // Old * and # shortcuts are now available on % and -; decimal retains its own shortcut.
 static final String KEYS=",123.456?789%0-";
 private static final String STORAGE_KEYS=",123.456?789*0#";
 static boolean active(String key){return !key.equals("?")&&key.length()==1&&KEYS.indexOf(key)>=0;}
 private static final String PREF="nine-number-phrases";
 static String[] values(Context context){return read(context,"");}
 static String[] aliases(Context context){return read(context,"alias/");}
 private static String[] read(Context context,String prefix){
  SharedPreferences prefs=context.getSharedPreferences(PREF,Context.MODE_PRIVATE);
  String[] result=new String[KEYS.length()];
  for(int i=0;i<result.length;i++)result[i]=active(KEYS.substring(i,i+1))?prefs.getString(prefix+STORAGE_KEYS.substring(i,i+1),""):"";
  return result;
 }
 static String[] snapshot(Context context){
  String[] values=values(context),aliases=aliases(context);
  String[] result=Arrays.copyOf(values,values.length*2);
  System.arraycopy(aliases,0,result,values.length,aliases.length);return result;
 }
 static String value(String[] values,String key){
  int index=key.length()==1?KEYS.indexOf(key):-1;
  return index<0||!active(key)?"":values[index];
 }
 static void save(Context context,String[] values){save(context,values,aliases(context));}
 static void save(Context context,String[] values,String[] aliases){editor(context,values,aliases).apply();}
 static boolean restore(Context context,String[] values,String[] aliases){return editor(context,values,aliases).commit();}
 private static SharedPreferences.Editor editor(Context context,String[] values,String[] aliases){
  if(values.length!=KEYS.length()||aliases.length!=KEYS.length())throw new IllegalArgumentException("shortcut count");
  SharedPreferences.Editor edit=context.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit().clear();
  for(int i=0;i<values.length;i++){
   String key=KEYS.substring(i,i+1);
   if(active(key)&&!values[i].isEmpty()){
    String storage=STORAGE_KEYS.substring(i,i+1);
    edit.putString(storage,values[i]);
    if(!aliases[i].isEmpty())edit.putString("alias/"+storage,aliases[i]);
   }
  }
  return edit;
 }
}
