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
 static final int CAP=20000;
 static final int PIN_COUNT=256, RELEVANCE_WINDOW=3000;
 static final String PREF="nine-choice-scores-v1", ON="enabled", SEQ="sequence";
 static Learning live;
 final SharedPreferences prefs;
 final Map<String,Long> scores=new HashMap<>();
 final Map<String,Integer> buckets=new HashMap<>();
 // A stable frequency/recency index keeps insertion and eviction logarithmic,
 // instead of scanning all 20,000 entries (twice for contextual learning).
 private static final class Retention implements Comparable<Retention>{
  final String key;final long value;
  Retention(String key,long value){this.key=key;this.value=value;}
  public int compareTo(Retention other){
   int order=Long.compare(value,other.value);
   return order!=0?order:key.compareTo(other.key);
  }
 }
 private final NavigableSet<Retention> eviction=new TreeSet<>();
 final Map<String,String> pinCache=new HashMap<>();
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
     put(key,(Long)e.getValue());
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
  scores.clear();buckets.clear();eviction.clear();pinCache.clear();sequence=0;version++;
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
 String pinBucket(String reading){
  String b=pinCache.get(reading);
  if(b==null){b=id("pin/"+reading);pinCache.put(reading,b);}
  return b;
 }
 private String pinKey(String reading,String word){
  String b=pinBucket(reading);return b+id(b+word);
 }
 boolean isPinned(String reading,String word){
  if(reading==null||reading.isEmpty()||word==null||word.isEmpty())return false;
  return preferredPin(pinKey(reading,word))!=null;
 }
 // Legacy pin hashes have no type bit. When a matching reading is seen,
 // mark the existing record without changing its timestamp or ranking.
 private Long preferredPin(String key){
  Long v=scores.get(key);
  if(v!=null&&(v>>>48)!=PIN_COUNT){
   v=((long)PIN_COUNT<<48)|(v&MASK);put(key,v);
   if(prefs!=null)prefs.edit().putLong(key,v).apply();
  }
  return v;
 }
 void pinReading(String reading,String word){
  if(!enabled||reading==null||reading.isEmpty()||word==null||word.isEmpty()||word.codePointCount(0,word.length())>12)return;
  String b=pinBucket(reading),key=b+id(b+word);
  Set<String> changed=new HashSet<>();
  for(String k:new ArrayList<>(scores.keySet()))
   if(k.startsWith(b)&&!k.equals(key)){remove(k);changed.add(k);}
  sequence++;version++;
  put(key,((long)PIN_COUNT<<48)|sequence);changed.add(key);
  if(scores.size()>CAP){String evicted=eviction.first().key;remove(evicted);changed.add(evicted);}
  persist(changed);
 }
 boolean unpinReading(String reading,String word){
  if(reading==null||reading.isEmpty()||word==null||word.isEmpty())return false;
  String key=pinKey(reading,word);
  if(remove(key)==null)return false;
  version++;persist(Collections.singleton(key));return true;
 }
 boolean hasLearned(String input,String word,String context){
  if(input==null||input.isEmpty()||word==null||word.isEmpty())return false;
  String g=bucket(input);
  if(scores.containsKey(g+id(g+word)))return true;
  if(context!=null&&!context.isEmpty()){
   String p=pair(g,context);
   if(scores.containsKey(p+id(p+word)))return true;
  }
  return false;
 }
 int forget(String input,String word,String context){
  if(input==null||input.isEmpty()||word==null||word.isEmpty())return 0;
  Set<String> removed=new HashSet<>();
  String g=bucket(input),key=g+id(g+word);
  if(remove(key)!=null)removed.add(key);
  if(context!=null&&!context.isEmpty()){
   String p=pair(g,context);key=p+id(p+word);
   if(remove(key)!=null)removed.add(key);
  }
  if(!removed.isEmpty()){version++;persist(removed);}
  return removed.size();
 }
 // The high bits store count and low 48 bits the last explicit choice ordinal.
 static final long MASK=(1L<<48)-1;
 long weight(long v){
  if(v==0)return 0;
  long age=sequence-(v&MASK);
  long count=Math.max(1,(v>>>48) / (1+age/RELEVANCE_WINDOW));
  return (count<<48)|(v&MASK);
 }
 private String pair(String group,String context){
  int n=context.codePointCount(0,context.length());
  return id("after/"+context.substring(context.offsetByCodePoints(0,Math.max(0,n-2)))+"/"+group);
 }
 private void put(String key,long value){
  Long old=scores.put(key,value);
  if(old!=null)eviction.remove(new Retention(key,old));
  else buckets.merge(key.substring(0,24),1,Integer::sum);
  eviction.add(new Retention(key,value));
 }
 private Long remove(String key){
  Long old=scores.remove(key);
  if(old!=null){
   eviction.remove(new Retention(key,old));
   String group=key.substring(0,24);
   int count=buckets.getOrDefault(group,0);
   if(count<=1)buckets.remove(group);else buckets.put(group,count-1);
  }
  return old;
 }
 private void rebuild(Map<String,Long> entries){
  scores.clear();buckets.clear();eviction.clear();pinCache.clear();
  for(Map.Entry<String,Long> item:entries.entrySet())put(item.getKey(),item.getValue());
 }
 private void persist(Collection<String> changed){
  if(prefs==null)return;
  SharedPreferences.Editor edit=prefs.edit().putLong(SEQ,sequence);
  for(String k:changed){
   Long v=scores.get(k);if(v==null)edit.remove(k);else edit.putLong(k,v);
  }
  edit.apply();
 }
 private void rewrite(){
  if(prefs!=null){
   SharedPreferences.Editor e=prefs.edit().clear().putBoolean(ON,enabled).putLong(SEQ,sequence);
   for(Map.Entry<String,Long> item:scores.entrySet())e.putLong(item.getKey(),item.getValue());
   e.apply();
  }
 }
 void restore(HistoryFile.Data data){
  rebuild(data.entries);sequence=data.sequence;version++;rewrite();
 }
 // Full restore must persist successfully before changing the live ranking.
 void restoreComplete(HistoryFile.Data data,boolean on)throws java.io.IOException{
  if(prefs!=null){
   SharedPreferences.Editor e=prefs.edit().clear().putBoolean(ON,on).putLong(SEQ,data.sequence);
   for(Map.Entry<String,Long> item:data.entries.entrySet())e.putLong(item.getKey(),item.getValue());
   if(!e.commit())throw new java.io.IOException("learning");
  }
  enabled=on;rebuild(data.entries);sequence=data.sequence;version++;
 }
 private long version;
 final class Change{
  final long before=sequence;
  final long guard=++version;
  final Map<String,Long> old=new HashMap<>();
  void capture(String key){if(!old.containsKey(key))old.put(key,scores.get(key));}
  void revert(){
   if(guard!=version)return;
   version++;sequence=before;
   for(Map.Entry<String,Long> item:old.entrySet()){
    if(item.getValue()==null)remove(item.getKey());
    else put(item.getKey(),item.getValue());
   }
   persist(old.keySet());
  }
 }
 void remember(String input,String word){learn(input,word,"");}
 Change learn(String input,String word,String context){
  if(!enabled||input.isEmpty()||word.isEmpty()||word.codePointCount(0,word.length())>12)return null;
  Change delta=new Change();
  String group=bucket(input);
  sequence++;
  bump(group,word,delta);
  if(!context.isEmpty())bump(pair(group,context),word,delta);
  persist(delta.old.keySet());
  return delta;
 }
 private void bump(String group,String word,Change delta){
  String key=group+id(group+word);
  delta.capture(key);
  long previous=scores.getOrDefault(key,0L);
  long record=(Math.min(255,(previous>>>48)+1)<<48)|sequence;
  put(key,record);
  if(scores.size()>CAP){
   // A completely full table of repeat words must still admit new ones.
   // Exclude records touched by this choice (normal + context), and never
   // sacrifice an explicit pin to admit an ordinary learned word.
   String evicted=key;
   for(Retention candidate:eviction){
    if((candidate.value>>>48)>=PIN_COUNT)break;
    if(!delta.old.containsKey(candidate.key)){evicted=candidate.key;break;}
   }
   delta.capture(evicted);remove(evicted);
  }
 }
 long score(String input,String word){
  String g=bucket(input);
  return weight(scores.getOrDefault(g+id(g+word),0L))>>>48;
 }
 static List<Choice> contextual(ZhuyinEngine engine,String input,List<Choice> normal,
   Learning l,String context,List<String> expected){
  if(context.isEmpty()||input.isEmpty()||normal.isEmpty())return normal;
  String pair=l==null?"":l.pair(l.bucket(input),context);
  boolean learned=l!=null&&l.buckets.containsKey(pair);
  if(!learned&&expected.isEmpty())return normal;
  List<Choice> all=engine.expanded(input,normal);
  Map<Choice,Integer> bonus=new IdentityHashMap<>();
  for(Choice c:all){
   if(c.consumed()!=input.length())continue;
   int index=expected.indexOf(c.word());
   int value=index<0?0:Math.max(1,32-index);
   if(learned){
    long uses=l.weight(l.scores.getOrDefault(pair+l.id(pair+c.word()),0L))>>>48;
    if(uses>=2)value+=200+(int)uses*40;
   }
   if(l!=null&&l.enabled&&l.isPinned(c.reading(),c.word()))value+=50000;
   if(value>0)bonus.put(c,value);
  }
  if(bonus.isEmpty())return normal;
  for(Choice c:all)if(c.consumed()==input.length()&&engine.isPersonal(c))bonus.put(c,100000);
  Choice first=all.get(0);
  if(l!=null&&first.consumed()==input.length()&&l.score(input,first.word())>=2)
   bonus.put(first,bonus.getOrDefault(first,0)+40);
  all.sort((x,y)->Integer.compare(bonus.getOrDefault(y,0),bonus.getOrDefault(x,0)));
  return new ArrayList<>(all.subList(0,Math.min(ZhuyinEngine.MAX_CANDIDATES,all.size())));
 }
 List<Choice> rank(ZhuyinEngine engine,String input,List<Choice> normal){
  if(!enabled||input.isEmpty()||scores.isEmpty())return normal;
  String group=bucket(input);
  boolean hasGroup=buckets.containsKey(group);
  List<Choice> all=engine.expanded(input,normal);
  // Only promote words still allowed by the current dictionary and tone filters.
  Map<Choice,Long> known=new IdentityHashMap<>();
  for(Choice c:all){
   if(c.consumed()!=input.length())continue;
   if(engine.isAuto(c))known.put(c,3L<<48);
   if(hasGroup){
    Long v=scores.get(group+id(group+c.word()));
    if(v!=null)known.put(c,Math.max(known.getOrDefault(c,0L),weight(v)));
   }
   String pb=pinBucket(c.reading());
   if(buckets.containsKey(pb)){
    Long pv=preferredPin(pb+id(pb+c.word()));
    if(pv!=null)known.put(c,(256L<<48)|(pv&MASK));
   }
  }
  if(known.isEmpty())return normal;
  // Keep the first full match above one-off taps. Two explicit choices promote it.
  if(!all.isEmpty()&&all.get(0).consumed()==input.length())
   known.put(all.get(0),Math.max(known.getOrDefault(all.get(0),0L),(2L<<48)-1));
  // An explicit personal dictionary entry beats both reading pins and passive history.
  for(Choice c:all)if(c.consumed()==input.length()&&engine.isPersonal(c))known.put(c,Long.MAX_VALUE);
  all.sort((a,b)->Long.compare(known.getOrDefault(b,0L),known.getOrDefault(a,0L)));
  return new ArrayList<>(all.subList(0,Math.min(ZhuyinEngine.MAX_CANDIDATES,all.size())));
 }
}
