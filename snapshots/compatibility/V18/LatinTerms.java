package tw.nine;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import java.util.*;

// Blank pronunciation in the existing two-column dictionary denotes a literal.
final class LatinTerms {
 static final int MIN=2, MAX=254;
 static boolean allowed(int type,int options){
  if(!Preedit.allowed(type)||(options&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0)return false;
  int variation=type&InputType.TYPE_MASK_VARIATION;
  return variation!=InputType.TYPE_TEXT_VARIATION_FILTER&&(type&InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)==0;
 }
 static boolean piece(String s){
  if(s==null||s.isEmpty()||s.length()>MAX)return false;
  for(int i=0;i<s.length();i++){
   char c=s.charAt(i);
   if((c<'!'||c>'~')&&"☺·™€¥«»©®°£¢¡¿".indexOf(c)<0)return false;
  }
  return true;
 }
 static boolean term(String s){return piece(s)&&s.length()>=MIN;}
 static boolean literal(PersonalDictionary.Entry item){return item.reading().isEmpty();}
 static boolean contains(List<PersonalDictionary.Entry> list,String raw){
  for(PersonalDictionary.Entry e:list)if(literal(e)&&raw.equals(e.word()))return true;
  return false;
 }
 // Scan only the small literal subset on a keystroke. Entries keep insertion order.
 static List<PersonalDictionary.Entry> index(List<PersonalDictionary.Entry> entries){
  List<PersonalDictionary.Entry> filtered=new ArrayList<>();
  for(PersonalDictionary.Entry e:entries)if(literal(e))filtered.add(e);
  return Collections.unmodifiableList(filtered);
 }
 static List<String> choices(String raw,List<PersonalDictionary.Entry> entries,List<String> spell){
  LinkedHashSet<String> found=new LinkedHashSet<>();
  found.add(raw);
  if(term(raw)){
   for(PersonalDictionary.Entry e:entries){
    String s=e.word();
    if(literal(e)&&!s.equals(raw)&&s.regionMatches(true,0,raw,0,raw.length()))found.add(s);
    if(found.size()>=7)break;
   }
  }
  for(String s:spell){if(found.size()>=10)break;found.add(s);}
  return new ArrayList<>(found);
 }
}
