package tw.nine;
import tw.nine.ZhuyinEngine.Choice;

// Only manual candidate choices from this editor are accumulated. No reading
// from the text field, and no disk writes until the user taps the plus.
final class PhraseDraft {
 String word="",reading="";
 boolean remaining;
 int parts;
 long last;
 PersonalDictionary.Entry offer;
 void clear(){word="";reading="";remaining=false;parts=0;last=0;offer=null;}
 boolean expired(long now){return parts>0 && !remaining && now-last>15000;}
 void add(Choice pick,boolean more,boolean manual,boolean permitted,long now,ZhuyinEngine engine){
  if(!permitted||(!manual&&parts==0)){clear();return;}
  String w=pick.word(),r=pick.reading();
  int count=w.codePointCount(0,w.length());
  if(!remaining&&(more||count>1||expired(now)))clear();
  if(w.isEmpty()||r.isEmpty()||!w.codePoints().allMatch(c->Character.UnicodeScript.of(c)==Character.UnicodeScript.HAN)){
   clear();return;
  }
  String nextWord=word+w;
  String nextReading=reading.isEmpty()?r:reading+" "+r;
  PersonalDictionary.Entry entry;
  try{
   entry=PersonalDictionary.entry(nextWord,ZhuyinEngine.displayReading(nextReading));
  }catch(IllegalArgumentException invalid){clear();return;}
  word=nextWord;reading=nextReading;last=now;parts++;remaining=more;offer=null;
  if(more||word.codePointCount(0,word.length())<2)return;
  Choice combined=new Choice(word,reading,0);
  if(engine.isPersonal(combined)||(parts==1&&engine.inLexicon(combined))){clear();return;}
  offer=entry;
 }
}
