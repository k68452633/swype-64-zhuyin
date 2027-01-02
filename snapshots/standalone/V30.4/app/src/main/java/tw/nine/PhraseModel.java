package tw.nine;

import java.io.*;

/** Bounded lookup of offline character sequences, with no string allocation per join. */
final class PhraseModel {
 private final long[] tags;
 private final short[] weights;
 private final int mask;
 PhraseModel(InputStream source)throws IOException{
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(source,32768))){
   int magic=in.readInt(),n=in.readInt();
   if(magic!=0x4e323350||n<=0||n>200000)throw new IOException("Phrase table");
   int size=1;while(size*3<n*4)size<<=1;
   mask=size-1;tags=new long[size];weights=new short[size];
   for(int i=0;i<n;i++){
    long h=in.readLong();short w=in.readShort();
    int p=slot(h);tags[p]=h;weights[p]=w;
   }
  }
 }
 private int slot(long h){
  int p=(int)((h*0x9e3779b97f4a7c15L)>>>32)&mask;
  while(tags[p]!=0&&tags[p]!=h)p=(p+1)&mask;
  return p;
 }
 int suffix(String text){
  long h=0;
  for(int i=text.length()-1;i>=Math.max(0,text.length()-6);i--)h=h*65599+text.charAt(i);
  return weights[slot(h)];
 }
 // Longest strong phrase spanning this seam. Never sum overlapping counts.
 int join(String left,String right){
  if(left.isEmpty()||right.length()>=6)return 0;
  long h=0;
  for(int i=right.length()-1;i>=0;i--)h=h*65599+right.charAt(i);
  int score=0;
  int lo=Math.max(0,left.length()+right.length()-6);
  for(int i=left.length()-1;i>=lo;i--){
   h=h*65599+left.charAt(i);
   int w=weights[slot(h)];
   if(w>=190)score=w;else if(score<190&&w>score)score=w;
  }
  return score;
 }
}
