package android.util;
import java.io.*;
public class AtomicFile {
 final File f;
 public AtomicFile(File f){this.f=f;}
 public File getBaseFile(){return f;}
 public FileInputStream openRead()throws FileNotFoundException{return new FileInputStream(f);}
 public FileOutputStream startWrite()throws IOException{return new FileOutputStream(f);}
 public void finishWrite(FileOutputStream x)throws IOException{x.close();}
 public void failWrite(FileOutputStream x)throws IOException{x.close();}
}
