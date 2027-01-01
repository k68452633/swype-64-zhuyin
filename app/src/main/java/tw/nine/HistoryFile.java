package tw.nine;
import java.io.*;
import java.security.*;
import java.util.*;

/** Portable V1 backup. No clipboard, text or phrase dictionary is included. */
final class HistoryFile {
 private static final int MAGIC=0x4E394C31, HEADER=16, CHECK=32, RECORD=56;
 static final int MAX_BYTES=HEADER+Learning.CAP*RECORD+CHECK;
 static final class Data {
  final long sequence;
  final Map<String,Long> entries;
  Data(long n,Map<String,Long> src){
   sequence=n;entries=Collections.unmodifiableMap(new TreeMap<>(src));
  }
  Data(Learning l){this(l.sequence,l.scores);}
 }
 private static byte[] hash(byte[] b,int n){
  try{
   MessageDigest md=MessageDigest.getInstance("SHA-256");
   md.update(b,0,n);return md.digest();
  }catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
 }
 static void write(OutputStream dest,Data d)throws IOException{
  if(d.entries.size()>Learning.CAP)throw new IOException("history capacity");
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  DataOutputStream out=new DataOutputStream(buffer);
  out.writeInt(MAGIC);out.writeLong(d.sequence);out.writeInt(d.entries.size());
  for(Map.Entry<String,Long> e:d.entries.entrySet()){out.writeBytes(e.getKey());out.writeLong(e.getValue());}
  out.flush();
  byte[] body=buffer.toByteArray();dest.write(body);dest.write(hash(body,body.length));dest.flush();
 }
 static Data read(InputStream source)throws IOException{
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  byte[] block=new byte[4096];
  int n;
  while((n=source.read(block))!=-1){
   if(n==0||buffer.size()+n>MAX_BYTES)throw new IOException();
   buffer.write(block,0,n);
  }
  byte[] data=buffer.toByteArray();int length=data.length-CHECK;
  if(length<HEADER||!MessageDigest.isEqual(hash(data,length),Arrays.copyOfRange(data,length,data.length)))throw new IOException();
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(data,0,length));
  if(in.readInt()!=MAGIC)throw new IOException();
  long seq=in.readLong();int size=in.readInt();
  if(seq<0||seq>Learning.MASK-100000000L||size<0||size>Learning.CAP||length!=HEADER+size*RECORD)throw new IOException();
  Map<String,Long> map=new HashMap<>();
  for(int j=0;j<size;j++){
   byte[] id=new byte[48];in.readFully(id);
   String k=new String(id,java.nio.charset.StandardCharsets.US_ASCII);
   long v=in.readLong(),count=v>>>48,t=v&Learning.MASK;
   if(count==0||count>Learning.PIN_COUNT||t<(count==Learning.PIN_COUNT?1:count)||t>seq||!k.matches("[0-9a-f]{48}")||map.put(k,v)!=null)throw new IOException();
  }
  return new Data(seq,map);
 }
}
