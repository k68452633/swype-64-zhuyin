package tw.nine;
import java.io.*;
import java.util.*;

/** V31.1: capacity, retention, legacy pin migration, full backup and rollback. */
public class CapacityTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 static byte[] history(HistoryFile.Data d)throws Exception{
  ByteArrayOutputStream out=new ByteArrayOutputStream();HistoryFile.write(out,d);return out.toByteArray();
 }
 static HistoryFile.Data read(byte[] b)throws Exception{return HistoryFile.read(new ByteArrayInputStream(b));}
 static FullBackup.Data roundtrip(FullBackup.Data d)throws Exception{
  ByteArrayOutputStream out=new ByteArrayOutputStream();FullBackup.write(out,d);
  return FullBackup.read(new ByteArrayInputStream(out.toByteArray()));
 }
 static FullBackup.Data sample(HistoryFile.Data h){
  String[] empty=new String[NumberPhrases.KEYS.length()];Arrays.fill(empty,"");
  return new FullBackup.Data(Collections.singletonList(PersonalDictionary.entry("美股","ㄇㄟˇ ㄍㄨˇ")),h,true,
   new int[]{100,1,0,36},new boolean[]{true,true,true,true,true,true,false,false},"FOLLOW","",
   empty,empty,Collections.singletonList(new ClipboardHistory.Entry("備份測試",false)));
 }
 public static void main(String[] args)throws Exception{
  check(Learning.CAP==20000,"capacity");
  Learning l=new Learning(null);
  for(int i=0;i<20;i++)l.remember("153","短");
  l.pinReading("ㄉㄨㄢ3","短");
  String legacyKey=l.scores.entrySet().stream().filter(e->e.getValue()>>>48==Learning.PIN_COUNT).findFirst().get().getKey();
  // Replay the old on-disk representation exactly, then recognize the reading.
  Map<String,Long> old=new HashMap<>(l.scores);
  old.put(legacyKey,(1L<<48)|(old.get(legacyKey)&Learning.MASK));
  HistoryFile.Data legacy=read(history(new HistoryFile.Data(l.sequence,old)));
  l.restore(legacy);
  check(l.isPinned("ㄉㄨㄢ3","短")&&(l.scores.get(legacyKey)>>>48)==Learning.PIN_COUNT,"legacy pin migration");
  l.remember("72","一次");
  for(int i=0;i<Learning.CAP+100;i++)l.remember("7288","測"+i);
  check(l.scores.size()==Learning.CAP,"cap maintained");
  check(l.hasLearned("153","短",""),"old frequent word retained");
  check(!l.hasLearned("72","一次",""),"old one-off evicted");
  check(l.isPinned("ㄉㄨㄢ3","短"),"pin retained");
  check(l.hasLearned("7288","測"+(Learning.CAP+99),""),"recent retained");
  l.remember("153","短");
  String group=l.bucket("153");
  long count=l.scores.entrySet().stream().filter(e->e.getKey().startsWith(group)).findFirst().get().getValue()>>>48;
  check(count==21,"retains frequency on long return, not decayed count");
  byte[] full=history(new HistoryFile.Data(l));
  check(full.length==HistoryFile.MAX_BYTES,"max-size history");
  Learning.Change undo=l.learn("7288","回復","前");
  check(l.scores.size()==Learning.CAP,"contextual cap");
  undo.revert();check(Arrays.equals(full,history(new HistoryFile.Data(l))),"undo restores both evictions");
  Learning restored=new Learning(null);restored.restore(read(full));
  check(restored.scores.equals(l.scores)&&restored.sequence==l.sequence,"full history restore");
  FullBackup.Data complete=roundtrip(sample(new HistoryFile.Data(restored)));
  check(complete.history.entries.equals(l.scores)&&complete.clips.size()==1,"full backup 20k plus clipboard preserved");
  restored.forget("153","短","");check(!restored.hasLearned("153","短",""),"forget");
  restored.unpinReading("ㄉㄨㄢ3","短");check(!restored.isPinned("ㄉㄨㄢ3","短"),"unpin");
  restored.clear();check(restored.scores.isEmpty()&&restored.buckets.isEmpty(),"clear");
  // Every old record has been selected twice: a new general/context pair
  // still gets admitted rather than instantly evicting itself.
  Learning saturated=new Learning(null);
  for(int i=0;i<Learning.CAP;i++){saturated.remember("72","高"+i);saturated.remember("72","高"+i);}
  saturated.learn("7288","新人","前");
  check(saturated.scores.size()==Learning.CAP&&saturated.score("7288","新人")==1,"new word admitted into fully repeated table");
  check(!saturated.hasLearned("72","高0","")&&!saturated.hasLearned("72","高1",""),"two weakest old records evicted");
  check(saturated.scores.values().stream().filter(v->v>>>48==1).count()==2,"both fresh records retained");
  if(args.length>0){
   FullBackup.Data user=FullBackup.read(new FileInputStream(args[0]));
   check(user.history.entries.size()==1024,"legacy 1024 entries");
   FullBackup.Data copied=roundtrip(user);
   check(copied.history.entries.equals(user.history.entries)&&copied.words.equals(user.words)&&copied.clips.equals(user.clips)
     &&Arrays.equals(copied.ints,user.ints)&&Arrays.equals(copied.flags,user.flags)&&Arrays.equals(copied.phrases,user.phrases)
     &&Arrays.equals(copied.aliases,user.aliases)&&copied.marks.equals(user.marks)&&copied.cursor.equals(user.cursor),"legacy full backup exact fields");
   System.out.println("V31.1: supplied legacy backup all fields verified; private content not printed");
  }
  System.out.println("V31.1: 20,000 bound, frequency retention, pin preservation, old pin migration, 2-entry undo, max backup, clear/forget OK");
 }
}
