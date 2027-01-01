package tw.nine;

import android.content.*;
import android.os.PersistableBundle;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.json.*;

/** Private text-only history; no background listener outside an active keyboard. */
final class ClipboardHistory {
 static final int RECENT=100,PINNED=100,MAX_BYTES=32768;
 static final String PREF="nine-clipboard";
 static final class Entry {
  final String text; final boolean pinned;
  Entry(String text,boolean pinned){this.text=text;this.pinned=pinned;}
  @Override public boolean equals(Object other){return other instanceof Entry&&text.equals(((Entry)other).text)&&pinned==((Entry)other).pinned;}
  @Override public int hashCode(){return text.hashCode()+(pinned?1:0);}
 }
 static boolean valid(String text){return text!=null&&!text.isEmpty()&&text.length()<=MAX_BYTES&&text.getBytes(StandardCharsets.UTF_8).length<=MAX_BYTES;}
 static boolean valid(List<Entry> list){
  int pins=0,recent=0;Set<String> texts=new HashSet<>();
  for(Entry e:list)if(!valid(e.text)||!texts.add(e.text)||(e.pinned?++pins>PINNED:++recent>RECENT))return false;
  return true;
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,0);}
 static List<Entry> entries(Context c){
  List<Entry> list=new ArrayList<>();
  try{
   JSONArray a=new JSONArray(prefs(c).getString("history","[]"));
   if(a.length()>RECENT+PINNED)return list;
   for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);list.add(new Entry(o.getString("text"),o.getBoolean("pin")));}
  }catch(JSONException | RuntimeException bad){return new ArrayList<>();}
  return valid(list)?list:new ArrayList<>();
 }
 static boolean replace(Context c,List<Entry> list){
  if(!valid(list))return false;
  JSONArray a=new JSONArray();
  try{for(Entry e:list)a.put(new JSONObject().put("text",e.text).put("pin",e.pinned));}
  catch(JSONException invalid){return false;}
  return prefs(c).edit().putString("history",a.toString()).commit();
 }
 static boolean record(Context c,String text){
  if(!valid(text))return false;
  List<Entry> list=entries(c);
  for(Entry e:list)if(e.text.equals(text)&&e.pinned)return true;
  list.removeIf(e->e.text.equals(text));
  list.add(0,new Entry(text,false));trim(list);
  return replace(c,list);
 }
 private static void trim(List<Entry> list){
  int recent=0;
  for(Iterator<Entry> it=list.iterator();it.hasNext();){Entry e=it.next();if(!e.pinned&&++recent>RECENT)it.remove();}
 }
 static boolean toggle(Context c,String text){
  List<Entry> list=entries(c);
  int pins=0;for(Entry e:list)if(e.pinned)pins++;
  for(int i=0;i<list.size();i++)if(list.get(i).text.equals(text)){
   Entry e=list.get(i);if(!e.pinned&&pins>=PINNED)return false;
   list.remove(i);list.add(0,new Entry(text,!e.pinned));trim(list);return replace(c,list);
  }
  return false;
 }
 static boolean delete(Context c,String text){
  List<Entry> list=entries(c);list.removeIf(e->e.text.equals(text));return replace(c,list);
 }
 static boolean clearRecent(Context c){
  List<Entry> list=entries(c);list.removeIf(e->!e.pinned);return replace(c,list);
 }
 static boolean allowed(EditorInfo info){
  if(info==null||(info.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0)return false;
  int kind=info.inputType&InputType.TYPE_MASK_CLASS,v=info.inputType&InputType.TYPE_MASK_VARIATION;
  if(kind==InputType.TYPE_CLASS_NUMBER&&v==InputType.TYPE_NUMBER_VARIATION_PASSWORD)return false;
  return kind!=InputType.TYPE_NULL&&(kind!=InputType.TYPE_CLASS_TEXT||Preedit.allowed(info.inputType));
 }
 private static boolean sensitive(ClipDescription d){
  PersistableBundle extras=d==null?null:d.getExtras();
  return extras!=null&&extras.getBoolean("android.content.extra.IS_SENSITIVE",false);
 }
 private static String signature(ClipDescription d,String text){
  try{
   byte[] digest=MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
   return (d==null?0:d.getTimestamp())+":"+android.util.Base64.encodeToString(digest,android.util.Base64.NO_WRAP);
  }catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
 }
 static boolean capture(Context c,ClipboardManager manager,boolean changed){
  try{
   if(manager==null)return false;
   ClipData clip=manager.getPrimaryClip();
   if(clip==null||clip.getItemCount()==0||sensitive(clip.getDescription()))return false;
   CharSequence value=clip.getItemAt(0).getText();
   if(value==null||value.length()>MAX_BYTES)return false;
   String text=value.toString();if(!valid(text))return false;
   String fingerprint=signature(clip.getDescription(),text);
   SharedPreferences p=prefs(c);
   if(!changed&&fingerprint.equals(p.getString("seen","")))return false;
   if(!record(c,text))return false;
   p.edit().putString("seen",fingerprint).apply();
   return true;
  }catch(RuntimeException unavailable){return false;}
 }
}
