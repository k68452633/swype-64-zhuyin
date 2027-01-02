package tw.nine;

import android.content.*;
import android.view.inputmethod.EditorInfo;
import android.text.InputType;
import java.util.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import tw.nine.ZhuyinEngine.Choice;

// IME and DictionaryActivity share one process. No editor text, raw keystrokes,
// words or chronological event log is written to the preference file.
final class Learning {
 static final int CAP=1024;
 static final String PREF="nine-choice-scores-v1", ON="enabled", SEQ="sequence";
 static Learning live;
 final SharedPreferences prefs;
 final Map<String,Long> scores=new HashMap<>();
 final Set<String> buckets=new HashSet<>();
 final MessageDigest digest;
 long sequence;
 boolean enabled=true;
 Learning(SharedPreferences p){
  prefs=p;
  try{digest=MessageDigest.getInstance("SHA-256");}
  catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
  if(p!=null){
   enabled=p.getBoolean(ON,true);sequence=p.getLong(SEQ,0);
   for(Map.Entry<String,?> e:p.getAll().entrySet()){
    String key=e.getKey();
    if(key.length()==48&&e.getValue() instanceof Long){
     scores.put(key,(Long)e.getValue());buckets.add(key.substring(0,24));
    }
   }
  }
 }
 static Learning get(Context c){
  if(live==null)live=new Learning(c.getApplicationContext().getSharedPreferences(PREF,Context.MODE_PRIVATE));
  return live;
 }
 static boolean allowed(int type,int options){
  return Preedit.allowed(type)&&(options&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0
    &&(type&InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)==0;
 }
 static Learning current(){
  if(!Local.enabled||Bar.ime==null)return null;
  EditorInfo info=Bar.ime.getCurrentInputEditorInfo();
  if(info==null||!allowed(info.inputType,info.imeOptions))return null;
  Learning l=get(Bar.ime);
  return l.enabled?l:null;
 }
 void enable(boolean state){
  enabled=state;
  if(prefs!=null)prefs.edit().putBoolean(ON,state).apply();
 }
 void clear(){
  scores.clear();buckets.clear();sequence=0;
  if(prefs!=null)prefs.edit().clear().putBoolean(ON,enabled).apply();
 }
 private static final String HEX="0123456789abcdef";
 private String id(String s){
  byte[] b=digest.digest(s.getBytes(StandardCharsets.UTF_8));
  char[] out=new char[24];
  for(int i=0;i<12;i++){
   out[i*2]=HEX.charAt((b[i]&255)>>>4);out[i*2+1]=HEX.charAt(b[i]&15);
  }
  return new String(out);
 }
 String bucket(String input){
  StringBuilder b=new StringBuilder("group/");
  for(int i=0;i<input.length();i++){
   char c=input.charAt(i);
   if(!Reading.boundary(c))b.append(ZhuyinEngine.digitOf(c));
  }
  return id(b.toString());
 }
 // The high bits store count and low 48 bits the last explicit choice ordinal.
 static final long MASK=(1L<<48)-1;
 long weight(long v){
  if(v==0)return 0;
  long age=sequence-(v&MASK);
  long count=Math.max(1,(v>>>48) / (1+age/300));
  return (count<<48)|(v&MASK);
 }
 void remember(String input,String word){
  if(!enabled||input.isEmpty()||word.isEmpty()||word.codePointCount(0,word.length())>12)return;
  String group=bucket(input),key=group+id(group+word);
  long previous=weight(scores.getOrDefault(key,0L));
  long record=(Math.min(255,(previous>>>48)+1)<<48)|(++sequence);
  scores.put(key,record);buckets.add(group);
  String evicted=null;
  if(scores.size()>CAP){
   evicted=Collections.min(scores.keySet(),Comparator.comparingLong(k->weight(scores.get(k))));
   scores.remove(evicted);
   buckets.clear();for(String k:scores.keySet())buckets.add(k.substring(0,24));
  }
  if(prefs!=null){
   SharedPreferences.Editor edit=prefs.edit().putLong(SEQ,sequence).putLong(key,record);
   if(evicted!=null)edit.remove(evicted);
   edit.apply();
  }
 }
 List<Choice> rank(ZhuyinEngine engine,String input,List<Choice> normal){
  if(!enabled||input.isEmpty()||scores.isEmpty())return normal;
  String group=bucket(input);
  if(!buckets.contains(group))return normal;
  // Only promote words still allowed by the current dictionary and tone filters.
  Map<Choice,Long> known=new IdentityHashMap<>();
  List<Choice> all=engine.expanded(input,normal);
  for(Choice c:all){
   if(c.consumed()!=input.length())continue;
   Long v=scores.get(group+id(group+c.word()));
   if(v!=null)known.put(c,weight(v));
  }
  if(known.isEmpty())return normal;
  // Keep the first full match above one-off taps. Two explicit choices promote it.
  if(!all.isEmpty()&&all.get(0).consumed()==input.length())
   known.put(all.get(0),Math.max(known.getOrDefault(all.get(0),0L),(2L<<48)-1));
  // An explicit personal dictionary entry beats passive selection history.
  if(!all.isEmpty()&&all.get(0).consumed()==input.length()&&engine.isPersonal(all.get(0)))
   known.put(all.get(0),Long.MAX_VALUE);
  all.sort((a,b)->Long.compare(known.getOrDefault(b,0L),known.getOrDefault(a,0L)));
  return new ArrayList<>(all.subList(0,Math.min(ZhuyinEngine.MAX_CANDIDATES,all.size())));
 }
}
