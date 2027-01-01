package tw.nine;
import android.content.*;
import android.os.SystemClock;
import android.view.inputmethod.InputConnection;
import java.util.*;

/** Local, bounded phrases built only from consecutive manually selected Han choices. */
final class AutoPhrases {
 static final int CAP=2000,MIN_USES=2,MAX_WORD=8;
 static final String PREF="nine-auto-phrases";
 static final long MASK=(1L<<48)-1;
 static final List<PersonalDictionary.Entry> EMPTY=Collections.emptyList();
 static AutoPhrases live;
 private static InputConnection owner;
 private static long last;
 private static final List<PersonalDictionary.Entry> tail=new ArrayList<>();
 final SharedPreferences prefs;
 final LinkedHashMap<PersonalDictionary.Entry,Long> records=new LinkedHashMap<>();
 long sequence,version;
 private List<PersonalDictionary.Entry> active;
 AutoPhrases(SharedPreferences p){
  prefs=p;if(p==null)return;
  sequence=p.getLong("sequence",0);
  if(sequence<0||sequence>MASK-100000000L)sequence=0;
  for(Map.Entry<String,?> item:p.getAll().entrySet()){
   String[] parts=item.getKey().split("\t",2);
   if(parts.length!=2||!(item.getValue() instanceof Long))continue;
   try{
    PersonalDictionary.Entry e=new PersonalDictionary.Entry(parts[0],parts[1]);
    long v=(Long)item.getValue();
    if(valid(e,v,sequence)&&records.size()<CAP)records.put(e,v);
   }catch(RuntimeException ignored){}
  }
 }
 static AutoPhrases get(Context c){
  if(live==null)live=new AutoPhrases(c.getApplicationContext().getSharedPreferences(PREF,0));
  return live;
 }
 static boolean validWord(PersonalDictionary.Entry e){
  int n=e.word().codePointCount(0,e.word().length());
  if(n<2||n>MAX_WORD||!e.word().codePoints().allMatch(c->Character.UnicodeScript.of(c)==Character.UnicodeScript.HAN)||ExcludedHan.contains(e.word()))return false;
  try{return e.equals(PersonalDictionary.entry(e.word(),ZhuyinEngine.displayReading(e.reading())))&&e.reading().split(" ").length==n;}catch(IllegalArgumentException ex){return false;}
 }
 static boolean valid(PersonalDictionary.Entry e,long v,long seq){
  long count=v>>>48,t=v&MASK;
  return count>=1&&count<=255&&t>=count&&t<=seq&&validWord(e);
 }
 static final class Data{
  final long sequence;final Map<PersonalDictionary.Entry,Long> entries;
  Data(long s,Map<PersonalDictionary.Entry,Long> e){sequence=s;entries=Collections.unmodifiableMap(new LinkedHashMap<>(e));}
 }
 Data snapshot(){return new Data(sequence,records);}
 static boolean valid(Data d){
  if(d==null||d.sequence<0||d.sequence>MASK-100000000L||d.entries.size()>CAP)return false;
  for(Map.Entry<PersonalDictionary.Entry,Long> e:d.entries.entrySet())if(!valid(e.getKey(),e.getValue(),d.sequence))return false;
  return true;
 }
 static String key(PersonalDictionary.Entry e){return e.word()+"\t"+e.reading();}
 void persist(Collection<PersonalDictionary.Entry> changed){
  if(prefs==null)return;
  SharedPreferences.Editor edit=prefs.edit().putLong("sequence",sequence);
  for(PersonalDictionary.Entry e:changed){Long v=records.get(e);if(v==null)edit.remove(key(e));else edit.putLong(key(e),v);}
  edit.apply();
 }
 boolean restore(Data d){
  if(!valid(d))return false;
  if(prefs!=null){
   SharedPreferences.Editor edit=prefs.edit().clear().putLong("sequence",d.sequence);
   for(Map.Entry<PersonalDictionary.Entry,Long> e:d.entries.entrySet())edit.putLong(key(e.getKey()),e.getValue());
   if(!edit.commit())return false;
  }
  records.clear();records.putAll(d.entries);sequence=d.sequence;version++;active=null;resetSession();return true;
 }
 List<PersonalDictionary.Entry> active(){
  if(active==null){
   List<PersonalDictionary.Entry> list=new ArrayList<>();
   for(Map.Entry<PersonalDictionary.Entry,Long> e:records.entrySet())if(e.getValue()>>>48>=MIN_USES)list.add(e.getKey());
   list.sort((a,b)->Long.compare(records.get(b),records.get(a)));
   active=Collections.unmodifiableList(list);
  }
  return active;
 }
 boolean forget(PersonalDictionary.Entry e){
  if(records.remove(e)==null)return false;
  version++;active=null;persist(Collections.singleton(e));resetSession();return true;
 }
 final class Change{
  final long before=sequence,guard=++version;
  final Map<PersonalDictionary.Entry,Long> old=new LinkedHashMap<>();
  final List<PersonalDictionary.Entry> previous=new ArrayList<>(tail);
  final InputConnection oldOwner=owner;
  final long oldLast=last;
  void capture(PersonalDictionary.Entry e){if(!old.containsKey(e))old.put(e,records.get(e));}
  void revert(){
   if(guard!=version)return;
   sequence=before;version++;
   for(Map.Entry<PersonalDictionary.Entry,Long> e:old.entrySet())if(e.getValue()==null)records.remove(e.getKey());else records.put(e.getKey(),e.getValue());
   active=null;persist(old.keySet());
   tail.clear();tail.addAll(previous);owner=oldOwner;last=oldLast;
  }
 }
 Change learn(List<PersonalDictionary.Entry> phrases){
  Change delta=new Change();
  LinkedHashSet<PersonalDictionary.Entry> unique=new LinkedHashSet<>(phrases);
  for(PersonalDictionary.Entry e:unique){
   if(!validWord(e))continue;
   sequence++;delta.capture(e);long v=records.getOrDefault(e,0L);
   records.put(e,(Math.min(255,(v>>>48)+1)<<48)|sequence);
   if(records.size()>CAP){
    PersonalDictionary.Entry victim=null;long weakest=Long.MAX_VALUE;
    for(Map.Entry<PersonalDictionary.Entry,Long> row:records.entrySet())if(!delta.old.containsKey(row.getKey())&&row.getValue()<weakest){weakest=row.getValue();victim=row.getKey();}
    if(victim==null)victim=e;
    delta.capture(victim);records.remove(victim);
   }
  }
  if(!delta.old.isEmpty()){active=null;persist(delta.old.keySet());}
  return delta;
 }
 static void resetSession(){tail.clear();owner=null;last=0;}
 static boolean permitted(){
  return Pulse.autoPhrases&&Learning.current()!=null&&Bar.ime!=null&&
   Suggestions.allowed(Bar.ime.getCurrentInputEditorInfo().inputType,Bar.ime.getCurrentInputEditorInfo().imeOptions);
 }
 static List<PersonalDictionary.Entry> choices(){
  return permitted()?get(Bar.ime).active():EMPTY;
 }
 static Change record(ZhuyinEngine.Choice c,String prior,boolean manual){
  if(!manual||!permitted()||Local.ic()==null){resetSession();return null;}
  PersonalDictionary.Entry part=new PersonalDictionary.Entry(c.word(),c.reading());
  int n=part.word().codePointCount(0,part.word().length());
  if(n<1||n>MAX_WORD||part.reading().isEmpty()||part.reading().split(" ").length!=n||!part.word().codePoints().allMatch(x->Character.UnicodeScript.of(x)==Character.UnicodeScript.HAN)){resetSession();return null;}
  long now=SystemClock.uptimeMillis();
  if(owner!=Local.ic()||prior.isEmpty()||now-last>15000)resetSession();
  else if(!tail.isEmpty()){
   String w=tail.get(tail.size()-1).word();
   if(!w.endsWith(prior)&&!prior.endsWith(w))resetSession();
  }
  AutoPhrases store=get(Bar.ime);
  List<PersonalDictionary.Entry> combined=new ArrayList<>();
  String word=part.word(),reading=part.reading();
  for(int i=tail.size()-1;i>=0&&i>=tail.size()-3;i--){
   PersonalDictionary.Entry old=tail.get(i);word=old.word()+word;reading=old.reading()+" "+reading;
   if(word.codePointCount(0,word.length())>MAX_WORD)break;
   combined.add(new PersonalDictionary.Entry(word,reading));
  }
  Change delta=store.learn(combined);
  tail.add(part);if(tail.size()>3)tail.remove(0);owner=Local.ic();last=now;
  return delta;
 }
}
