package tw.nine;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.security.*;
import java.util.*;

/** Versioned, checksummed, bounded local backup. Includes saved clipboard history, never the live editor or system clip. */
final class FullBackup {
 private static final int MAGIC=0x4E394231, LIMIT=16*1024*1024, STRING=2*1024*1024;
 private static final String[] INT_KEYS={"height","vibe","theme","toneDp"};
 private static final int[] DEFAULTS={100,0,0,26}, MIN={80,0,0,16}, MAX={125,3,2,36};
 private static final String[] BOOL_KEYS={"context","undo","guardEnter","guardField","guardHide","guardApp","keyboardPreview","nextPrediction"};
 private static final boolean[] BOOL_DEFAULT={true,true,true,true,true,true,false,false};
 static final class Data {
  final List<PersonalDictionary.Entry> words;
  final HistoryFile.Data history;
  final boolean learning;
  final int[] ints;
  final boolean[] flags;
  final String cursor,marks;
  final String[] phrases,aliases;
  final List<ClipboardHistory.Entry> clips;
  final int[] fonts; final boolean autoEnabled; final AutoPhrases.Data auto; final Boolean toneTolerance; final String[] emoji;
  Data(List<PersonalDictionary.Entry> words,HistoryFile.Data history,boolean learning,int[] ints,boolean[] flags,
       String cursor,String marks,String[] phrases,String[] aliases,List<ClipboardHistory.Entry> clips){
   this(words,history,learning,ints,flags,cursor,marks,phrases,aliases,clips,Pulse.FONT_DEFAULT,true,null);
  }
  Data(List<PersonalDictionary.Entry> words,HistoryFile.Data history,boolean learning,int[] ints,boolean[] flags,
       String cursor,String marks,String[] phrases,String[] aliases,List<ClipboardHistory.Entry> clips,int[] fonts,boolean autoEnabled,AutoPhrases.Data auto){
   this(words,history,learning,ints,flags,cursor,marks,phrases,aliases,clips,fonts,autoEnabled,auto,null);
  }
  Data(List<PersonalDictionary.Entry> words,HistoryFile.Data history,boolean learning,int[] ints,boolean[] flags,
       String cursor,String marks,String[] phrases,String[] aliases,List<ClipboardHistory.Entry> clips,int[] fonts,boolean autoEnabled,AutoPhrases.Data auto,Boolean toneTolerance){
   this(words,history,learning,ints,flags,cursor,marks,phrases,aliases,clips,fonts,autoEnabled,auto,toneTolerance,null);
  }
  Data(List<PersonalDictionary.Entry> words,HistoryFile.Data history,boolean learning,int[] ints,boolean[] flags,
       String cursor,String marks,String[] phrases,String[] aliases,List<ClipboardHistory.Entry> clips,int[] fonts,boolean autoEnabled,AutoPhrases.Data auto,Boolean toneTolerance,String[] emoji){
   this.fonts=fonts.clone();this.autoEnabled=autoEnabled;this.auto=auto;this.toneTolerance=toneTolerance;this.emoji=emoji==null?null:emoji.clone();
   this.words=PersonalDictionary.merge(Collections.emptyList(),words);this.history=history;this.learning=learning;
   this.ints=ints.clone();this.flags=flags.clone();this.cursor=cursor;this.marks=marks;
   this.phrases=phrases.clone();this.aliases=aliases.clone();
   this.clips=clips==null?null:Collections.unmodifiableList(new ArrayList<>(clips));
  }
 }
 static Data capture(Context context)throws IOException{
  SharedPreferences prefs=context.getSharedPreferences(Pulse.PREF,0);
  int[] ints=new int[INT_KEYS.length];boolean[] flags=new boolean[BOOL_KEYS.length];
  for(int i=0;i<ints.length;i++)ints[i]=Math.min(MAX[i],Math.max(MIN[i],prefs.getInt(INT_KEYS[i],DEFAULTS[i])));
  for(int i=0;i<flags.length;i++)flags[i]=prefs.getBoolean(BOOL_KEYS[i],BOOL_DEFAULT[i]);
  int[] fonts=Pulse.FONT_DEFAULT.clone();
  for(int i=0;i<fonts.length;i++)fonts[i]=Math.max(Pulse.FONT_MIN[i],Math.min(Pulse.FONT_MAX[i],prefs.getInt(Pulse.FONT_KEYS[i],fonts[i])));
  Learning l=Learning.get(context);
  return new Data(DictionaryStore.get(context).entries(),new HistoryFile.Data(l),l.enabled,ints,flags,
   CursorMode.read(prefs.getString("cursorMode",null)).name(),prefs.getString(Marks.KEY,""),
   NumberPhrases.values(context),NumberPhrases.aliases(context),ClipboardHistory.entries(context),fonts,prefs.getBoolean("autoPhrases",true),AutoPhrases.get(context).snapshot(),prefs.getBoolean("toneTolerance",true),EmojiPrefs.values(context));
 }
 private static byte[] hash(byte[] data,int length){
  try{MessageDigest md=MessageDigest.getInstance("SHA-256");md.update(data,0,length);return md.digest();}
  catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
 }
 private static void blob(DataOutputStream out,byte[] bytes,int limit)throws IOException{
  if(bytes.length>limit)throw new IOException("section too large");out.writeInt(bytes.length);out.write(bytes);
 }
 private static byte[] blob(DataInputStream in,int limit)throws IOException{
  int size=in.readInt();if(size<0||size>limit||size>in.available())throw new IOException("section");
  byte[] bytes=new byte[size];in.readFully(bytes);return bytes;
 }
 private static void string(DataOutputStream out,String value,int limit)throws IOException{
  blob(out,value.getBytes(StandardCharsets.UTF_8),limit);
 }
 private static String string(DataInputStream in,int limit)throws IOException{
  return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
   .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(blob(in,limit))).toString();
 }
 private static void validate(Data data)throws IOException{
  if(data.ints.length!=INT_KEYS.length||data.flags.length!=BOOL_KEYS.length
   ||data.phrases.length!=NumberPhrases.KEYS.length()||data.aliases.length!=NumberPhrases.KEYS.length())throw new IOException("settings");
  for(int i=0;i<data.ints.length;i++)if(data.ints[i]<MIN[i]||data.ints[i]>MAX[i])throw new IOException("setting range");
  if(data.fonts.length!=Pulse.FONT_KEYS.length)throw new IOException("fonts");
  for(int i=0;i<data.fonts.length;i++)if(data.fonts[i]<Pulse.FONT_MIN[i]||data.fonts[i]>Pulse.FONT_MAX[i])throw new IOException("font range");
  if(data.emoji!=null&&(data.toneTolerance==null||!EmojiPrefs.validBackup(data.emoji)))throw new IOException("emoji");
  if(data.toneTolerance!=null&&data.auto==null)throw new IOException("tone setting");
  if(data.auto!=null&&(data.clips==null||!AutoPhrases.valid(data.auto)))throw new IOException("auto phrases");
  if(data.clips!=null&&!ClipboardHistory.valid(data.clips))throw new IOException("clipboard");
  if(!CursorMode.read(data.cursor).name().equals(data.cursor))throw new IOException("cursor");
 }
 static void write(OutputStream destination,Data data)throws IOException{
  validate(data);
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  DataOutputStream out=new DataOutputStream(bytes);
  out.writeInt(MAGIC);out.writeInt(data.emoji!=null?(data.emoji.length==EmojiPrefs.LEGACY_COUNT?5:6):data.toneTolerance!=null?4:data.auto!=null?3:data.clips==null?1:2);out.writeBoolean(data.learning);
  StringWriter dictionary=new StringWriter();PersonalDictionary.write(dictionary,data.words);
  string(out,dictionary.toString(),4*1024*1024);
  ByteArrayOutputStream history=new ByteArrayOutputStream();HistoryFile.write(history,data.history);blob(out,history.toByteArray(),HistoryFile.MAX_BYTES);
  for(int v:data.ints)out.writeInt(v);
  for(boolean v:data.flags)out.writeBoolean(v);
  string(out,data.cursor,64);string(out,data.marks,64*1024);
  for(int i=0;i<data.phrases.length;i++){string(out,data.phrases[i],STRING);string(out,data.aliases[i],STRING);
   if(bytes.size()>LIMIT-32)throw new IOException("backup too large");}
  if(data.clips!=null){out.writeInt(data.clips.size());for(ClipboardHistory.Entry e:data.clips){out.writeBoolean(e.pinned);string(out,e.text,ClipboardHistory.MAX_BYTES);if(bytes.size()>LIMIT-32)throw new IOException("backup too large");}}
  if(data.auto!=null){
   for(int font:data.fonts)out.writeInt(font);
   out.writeBoolean(data.autoEnabled);out.writeLong(data.auto.sequence);out.writeInt(data.auto.entries.size());
   for(Map.Entry<PersonalDictionary.Entry,Long> row:data.auto.entries.entrySet()){
    string(out,row.getKey().word(),256);string(out,row.getKey().reading(),256);out.writeLong(row.getValue());
   }
  }
  if(data.toneTolerance!=null)out.writeBoolean(data.toneTolerance);
  if(data.emoji!=null)for(String emoji:data.emoji)string(out,emoji,EmojiPrefs.MAX_BYTES);
  if(bytes.size()>LIMIT-32)throw new IOException("backup too large");
  out.flush();byte[] content=bytes.toByteArray();destination.write(content);destination.write(hash(content,content.length));destination.flush();
 }
 static Data read(InputStream source)throws IOException{
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();byte[] block=new byte[8192];int n;
  while((n=source.read(block))!=-1){if(n==0||buffer.size()+n>LIMIT)throw new IOException("backup size");buffer.write(block,0,n);}
  byte[] raw=buffer.toByteArray();int length=raw.length-32;
  if(length<9||!MessageDigest.isEqual(hash(raw,length),Arrays.copyOfRange(raw,length,raw.length)))throw new IOException("checksum");
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw,0,length));
  if(in.readInt()!=MAGIC)throw new IOException("format");
  int version=in.readInt();if(version!=1&&version!=2&&version!=3&&version!=4&&version!=5&&version!=6)throw new IOException("format");
  boolean learning=in.readBoolean();
  List<PersonalDictionary.Entry> words=PersonalDictionary.read(new ByteArrayInputStream(blob(in,4*1024*1024)));
  HistoryFile.Data history=HistoryFile.read(new ByteArrayInputStream(blob(in,HistoryFile.MAX_BYTES)));
  int[] ints=new int[INT_KEYS.length];boolean[] flags=new boolean[BOOL_KEYS.length];
  for(int i=0;i<ints.length;i++)ints[i]=in.readInt();
  for(int i=0;i<flags.length;i++)flags[i]=in.readBoolean();
  String cursor=string(in,64),marks=string(in,64*1024);
  String[] phrases=new String[NumberPhrases.KEYS.length()],aliases=new String[phrases.length];
  for(int i=0;i<phrases.length;i++){phrases[i]=string(in,STRING);aliases[i]=string(in,STRING);}
  List<ClipboardHistory.Entry> clips=null;
  if(version>=2){
   int count=in.readInt();if(count<0||count>ClipboardHistory.RECENT+ClipboardHistory.PINNED)throw new IOException("clipboard count");
   clips=new ArrayList<>();
   for(int i=0;i<count;i++){boolean pin=in.readBoolean();clips.add(new ClipboardHistory.Entry(string(in,ClipboardHistory.MAX_BYTES),pin));}
  }
  int[] fonts=Pulse.FONT_DEFAULT.clone();boolean autoEnabled=true;AutoPhrases.Data auto=null;
  if(version>=3){
   for(int i=0;i<fonts.length;i++)fonts[i]=in.readInt();
   autoEnabled=in.readBoolean();long sequence=in.readLong();int count=in.readInt();
   if(count<0||count>AutoPhrases.CAP)throw new IOException("auto count");
   Map<PersonalDictionary.Entry,Long> entries=new LinkedHashMap<>();
   for(int i=0;i<count;i++){
    PersonalDictionary.Entry e=new PersonalDictionary.Entry(string(in,256),string(in,256));
    if(entries.put(e,in.readLong())!=null)throw new IOException("duplicate phrase");
   }
   auto=new AutoPhrases.Data(sequence,entries);
  }
  Boolean toneTolerance=version>=4?in.readBoolean():null;
  String[] emoji=null;
  if(version>=5){emoji=new String[version==5?EmojiPrefs.LEGACY_COUNT:EmojiPrefs.COUNT];for(int i=0;i<emoji.length;i++)emoji[i]=string(in,EmojiPrefs.MAX_BYTES);}
  if(in.available()!=0)throw new IOException("trailing bytes");
  Data data=new Data(words,history,learning,ints,flags,cursor,marks,phrases,aliases,clips,fonts,autoEnabled,auto,toneTolerance,emoji);validate(data);return data;
 }
 private static void apply(Context context,Data data)throws IOException{
  DictionaryStore.get(context).replaceEntries(data.words);
  SharedPreferences prefs=context.getSharedPreferences(Pulse.PREF,0);
  SharedPreferences.Editor edit=prefs.edit().clear();
  for(int i=0;i<Pulse.FONT_KEYS.length;i++)edit.putInt(Pulse.FONT_KEYS[i],data.auto==null?prefs.getInt(Pulse.FONT_KEYS[i],Pulse.FONT_DEFAULT[i]):data.fonts[i]);
  edit.putBoolean("autoPhrases",data.auto==null?prefs.getBoolean("autoPhrases",true):data.autoEnabled);
  edit.putBoolean("toneTolerance",data.toneTolerance==null?prefs.getBoolean("toneTolerance",true):data.toneTolerance);
  for(int i=0;i<INT_KEYS.length;i++)edit.putInt(INT_KEYS[i],data.ints[i]);
  for(int i=0;i<BOOL_KEYS.length;i++)edit.putBoolean(BOOL_KEYS[i],data.flags[i]);
  edit.putString("cursorMode",data.cursor).putString(Marks.KEY,data.marks);
  if(!edit.commit()||!NumberPhrases.restore(context,data.phrases,data.aliases))throw new IOException("settings");
  Learning.get(context).restoreComplete(data.history,data.learning);
  if(data.clips!=null&&!ClipboardHistory.replace(context,data.clips))throw new IOException("clipboard");
  if(data.auto!=null&&!AutoPhrases.get(context).restore(data.auto))throw new IOException("auto phrases");
  if(data.emoji!=null&&!EmojiPrefs.restoreBackup(context,data.emoji))throw new IOException("emoji");
  AutoPhrases.resetSession();
 }
 static void restore(Context context,Data data)throws IOException{
  validate(data);Data before=capture(context);
  try{apply(context,data);}
  catch(IOException|RuntimeException failure){
   try{apply(context,before);}catch(IOException|RuntimeException rollback){failure.addSuppressed(rollback);}
   throw new IOException("restore failed",failure);
  }finally{Pulse.load(context);}
 }
}
