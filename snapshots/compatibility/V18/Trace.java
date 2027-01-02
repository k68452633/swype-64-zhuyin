package tw.nine;
import java.io.*;
import java.nio.charset.StandardCharsets;
// Read only bounded protobuf fields from Android debuggerd tombstone.proto.
// No file paths, registers, memory, logs, user text or raw abort messages are exported.
final class Trace {
 static final int LIMIT=6*1024*1024;
 static final class Block {
  final byte[] data; final int start,end;
  int at,field,wire,low; long value;
  Block(byte[] b,int start,int end){data=b;this.start=start;this.end=end;at=start;}
  long var() throws IOException {
   long x=0;
   for(int i=0;i<64&&at<end;i+=7){int a=data[at++]&255;x|=(long)(a&127)<<i;if(a<128)return x;}
   throw new IOException();
  }
  boolean next()throws IOException{
   if(at==end)return false;
   long tag=var();field=(int)(tag>>>3);wire=(int)(tag&7);value=0;
   if(field<=0)throw new IOException();
   if(wire==0){value=var();low=at;return true;}
   long size=wire==1?8:wire==2?var():wire==5?4:-1;
   if(size<0||size>end-at)throw new IOException();
   low=at;at+=(int)size;return true;
  }
  Block child(){return new Block(data,low,at);}
  String text(){return new String(data,low,Math.min(1024,at-low),StandardCharsets.UTF_8);}
 }
 static String parse(InputStream in)throws IOException{
  if(in==null)return "系統未提供原生堆疊";
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  byte[] chunk=new byte[8192];int n;
  while((n=in.read(chunk))!=-1){if(bytes.size()+n>LIMIT)throw new IOException();bytes.write(chunk,0,n);}
  Block root=new Block(bytes.toByteArray(),0,bytes.size());
  long tid=-1;String signal="",category="";
  while(root.next()){
   if(root.field==6)tid=root.value;
   if(root.field==10){Block sig=root.child();while(sig.next())if(sig.field==2&&sig.text().matches("SIG[A-Z0-9]{2,16}"))signal=sig.text();}
   if(root.field==14){
    String msg=root.text();
    for(String kind:new String[]{"JNI DETECTED ERROR","FORTIFY","Scudo","stack corruption","assertion","invalid pthread","fdsan","Check failed","terminating with uncaught exception"})
     if(msg.contains(kind)){category=kind;break;}
   }
  }
  StringBuilder result=new StringBuilder(signal+" "+category);
  root.at=0;
  while(root.next())if(root.field==16){
   Block entry=root.child(),thread=null;long key=-2;
   while(entry.next()){if(entry.field==1)key=entry.value;else if(entry.field==2)thread=entry.child();}
   if(key!=tid||thread==null)continue;
   int index=0;
   while(thread.next())if(thread.field==4){
    Block frame=thread.child();String lib="";long offset=0;
    while(frame.next()){
     if(frame.field==1)offset=frame.value;
     if(frame.field==6){String path=frame.text();lib=path.substring(path.lastIndexOf('/')+1);}
    }
    if(lib.matches("lib[a-zA-Z0-9_+.\\-]{1,60}\\.so")&&(index<9||lib.equals("libSwypeCore.so")))
     result.append("\n#").append(index).append(" ").append(lib).append(" +0x").append(Long.toHexString(offset));
    if(++index>=60||result.length()>850)break;
   }
   break;
  }
  return result.toString().trim().isEmpty()?"未取得可用的原生堆疊":result.toString();
 }
}
