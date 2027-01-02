package tw.nine;
import java.io.*;
import java.util.*;

// Symmetric deletes on short prefixes. Candidate hashes are always checked
// against the full word with optimal string alignment distance. Worker-only.
final class Spell {
 static final int PREFIX=7, SECOND=16000, MASK=(1<<18)-1;
 final String[] words;
 final int[] rank,head=new int[MASK+1],next,entry,seen;
 int used,epoch;
 final int[] a=new int[26],b=new int[26],c=new int[26];
 final int[] best=new int[8],score=new int[8];
 int size;
 final Map<String,String> proper=new HashMap<>();
 Spell(Reader reader)throws IOException{
  ArrayList<String> list=new ArrayList<>();
  int[] rs=new int[100000];
  int slots=1;
  try(BufferedReader r=new BufferedReader(reader)){
   String line;
   while((line=r.readLine())!=null){
    int tab=line.indexOf('\t');
    String w=line.substring(0,tab);
    int v=Integer.parseInt(line.substring(tab+1));rs[list.size()]=v;list.add(w);
    int n=Math.min(PREFIX,w.length());
    slots+=1+n+(v<SECOND?n*(n-1)/2:0);
   }
  }
  words=list.toArray(new String[0]);rank=Arrays.copyOf(rs,words.length);
  seen=new int[words.length];next=new int[slots];entry=new int[slots];
  for(int i=0;i<words.length;i++)index(words[i],i);
  for(String name:("I Monday Tuesday Wednesday Thursday Friday Saturday Sunday January February March April May June July August September October November December English Chinese Japanese German French Spanish Taiwan Taipei Android YouTube Google Facebook Instagram Microsoft Bluetooth WiFi iPhone ChatGPT OpenAI GitHub Gmail Swype").split(" "))proper.put(name.toLowerCase(Locale.ROOT),name);
 }
 static int hash(String s,int n,int skip,int skip2){
  int h=1;
  for(int k=0;k<n;k++)if(k!=skip&&k!=skip2)h=h*31+s.charAt(k);
  return (h^(h>>>16))&MASK;
 }
 void index(String s,int id){
  int n=Math.min(s.length(),PREFIX);
  for(int i=-1;i<n;i++){
   link(hash(s,n,i,-1),id);
   if(i>=0&&rank[id]<SECOND)for(int j=i+1;j<n;j++)link(hash(s,n,i,j),id);
  }
 }
 void link(int bucket,int id){
  entry[++used]=id;next[used]=head[bucket];head[bucket]=used;
 }
 int distance(String x,String y,int limit){
  int m=x.length(),n=y.length();
  if(Math.abs(m-n)>limit)return limit+1;
  int[] prev=b,older=a,row=c;
  for(int j=0;j<=n;j++)prev[j]=j;
  for(int i=1;i<=m;i++){
   row[0]=i;int low=i;
   for(int j=1;j<=n;j++){
    int v=Math.min(Math.min(row[j-1],prev[j])+1,prev[j-1]+(x.charAt(i-1)==y.charAt(j-1)?0:1));
    if(i>1&&j>1&&x.charAt(i-1)==y.charAt(j-2)&&x.charAt(i-2)==y.charAt(j-1))
     v=Math.min(v,older[j-2]+1);
    row[j]=v;low=Math.min(low,v);
   }
   if(low>limit)return limit+1;
   int[] spare=older;older=prev;prev=row;row=spare;
  }
  return prev[n];
 }
 void add(int id,int value){
  int i=0;
  while(i<size&&value>=score[i])i++;
  if(i>=best.length)return;
  if(size<best.length)size++;
  for(int k=size-1;k>i;k--){score[k]=score[k-1];best[k]=best[k-1];}
  score[i]=value;best[i]=id;
 }
 void lookup(String x,int bucket,int limit){
  for(int p=head[bucket];p!=0;p=next[p]){
   int id=entry[p];if(seen[id]==epoch)continue;
   seen[id]=epoch;
   String w=words[id];
   if(w.length()<2||Math.abs(w.length()-x.length())>limit||w.startsWith(x))continue;
   int dist=distance(x,w,limit);
   if(dist>limit)continue;
   int v=dist*100000+rank[id];
   if(x.charAt(0)!=w.charAt(0))v+=3500;
   if(x.length()==w.length())v-=1000;
   if(x.length()==w.length()+1)v+=1000;
   if(x.length()+1==w.length()&&w.endsWith(x.substring(1)))v-=500;
   if(w.length()==x.length()+1){
    int j=0;while(j<x.length()&&w.charAt(j)==x.charAt(j))j++;
    if(j>0&&w.charAt(j)==w.charAt(j-1))v-=11000;
    else if(j>0&&j<x.length())v-=3000;
   }
   if(w.length()==x.length()&&dist==1){
    for(int j=0;j<w.length();j++)if(w.charAt(j)!=x.charAt(j)){
     if(j+1<w.length()&&w.charAt(j+1)==x.charAt(j)&&w.charAt(j)==x.charAt(j+1))v-=5000;
     break;
    }
   }
   add(id,v);
  }
 }
 static boolean letters(String s){
  if(s.isEmpty()||s.length()>24)return false;
  for(int i=0;i<s.length();i++){char ch=s.charAt(i);if(!(ch>='a'&&ch<='z'||ch>='A'&&ch<='Z'))return false;}
  return true;
 }
 String form(String w,String raw){
  if(raw.length()>1&&raw.equals(raw.toUpperCase(Locale.ROOT)))return w.toUpperCase(Locale.ROOT);
  if(proper.containsKey(w))return proper.get(w);
  return Character.isUpperCase(raw.charAt(0))?Character.toUpperCase(w.charAt(0))+w.substring(1):w;
 }
 int highlight(String raw,List<String> list){
  if(list.size()<2)return 0;
  String key=raw.toLowerCase(Locale.ROOT);
  if(Arrays.binarySearch(words,key)>=0)return form(key,raw).equals(raw)?0:1;
  return key.length()>=3?1:0;
 }
 List<String> suggest(String raw){
  if(!letters(raw))return Collections.emptyList();
  String x=raw.toLowerCase(Locale.ROOT);
  int pos=Arrays.binarySearch(words,x);
  boolean exact=pos>=0;
  size=0;
  if(++epoch==0){Arrays.fill(seen,0);epoch=1;}
  LinkedHashSet<String> result=new LinkedHashSet<>();result.add(raw);
  if(exact)result.add(form(x,raw));
  int start=exact?pos+1:-pos-1;
  for(int k=start;k<words.length&&words[k].startsWith(x);k++){
   int penalty=exact||x.length()<3?0:words[k].length()==x.length()+1?102000:195000;
   add(k,penalty+rank[k]);
  }
  if(!exact&&x.length()>=3){
   int n=Math.min(PREFIX,x.length()),limit=x.length()<5?1:2;
   for(int i=-1;i<n;i++){
    lookup(x,hash(x,n,i,-1),limit);
    if(i>=0&&limit==2)for(int j=i+1;j<n;j++)lookup(x,hash(x,n,i,j),limit);
   }
  }
  for(int i=0;i<size;i++)result.add(form(words[best[i]],raw));
  return new ArrayList<>(result);
 }
}
