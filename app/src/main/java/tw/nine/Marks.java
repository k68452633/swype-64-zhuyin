package tw.nine;

import android.content.*;
import java.util.*;

/** Custom ordering for the left-rail punctuation list, editable by direct drag. */
final class Marks {
 static final String KEY="marks";
 static void close(){MarkDrag.cancelRail();}
 static List<String> defaults(Context c){
  int id=c.getResources().getIdentifier("chinese_symbol","array",c.getPackageName());
  if(id==0)return Collections.emptyList();
  return new ArrayList<>(Arrays.asList(c.getResources().getStringArray(id)));
 }

 static List<String> merge(List<String> base,String saved){
  if(saved==null||saved.isEmpty())return new ArrayList<>(base);
  Set<String> allowed=new LinkedHashSet<>(base);
  LinkedHashSet<String> out=new LinkedHashSet<>();
  for(String s:saved.split("\t"))if(allowed.contains(s))out.add(s);
  out.addAll(allowed);
  return new ArrayList<>(out);
 }

 static String encode(List<String> list){
  StringBuilder sb=new StringBuilder();
  for(int i=0;i<list.size();i++){if(i>0)sb.append('\t');sb.append(list.get(i));}
  return sb.toString();
 }

 static List<String> load(Context c){
  List<String> base=defaults(c);
  SharedPreferences p=c.getSharedPreferences(Pulse.PREF,0);
  return merge(base,p.getString(KEY,""));
 }

 static void save(Context c,List<String> list){
  c.getSharedPreferences(Pulse.PREF,0).edit().putString(KEY,encode(list)).apply();
 }

 static void reset(Context c){
  c.getSharedPreferences(Pulse.PREF,0).edit().remove(KEY).apply();
 }

 static int move(List<String> list,int from,int to){
  if(from<0||from>=list.size())return from;
  to=Math.max(0,Math.min(list.size()-1,to));
  if(from==to)return from;
  String item=list.remove(from);
  list.add(to,item);
  return to;
 }

}
