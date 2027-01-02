package tw.nine;
import java.io.*;
import java.util.*;
final class NextWords {
 final HashMap<String,String[]> table=new HashMap<>();
 NextWords(Reader source)throws IOException{
  try(BufferedReader r=new BufferedReader(source)){
   String line;
   while((line=r.readLine())!=null){
    int split=line.indexOf('\t');
    if(split>0)table.put(line.substring(0,split),line.substring(split+1).split("\t"));
   }
  }
 }
 static String append(String old,String value){
  String s=old+value;
  int cut=s.offsetByCodePoints(s.length(),-Math.min(4,s.codePointCount(0,s.length())));
  return s.substring(cut);
 }
 List<String> suggest(String context){
  for(int i=0;i<context.length();i=context.offsetByCodePoints(i,1)){
   String[] hit=table.get(context.substring(i));
   if(hit!=null)return Arrays.asList(hit);
  }
  return Collections.emptyList();
 }
}
