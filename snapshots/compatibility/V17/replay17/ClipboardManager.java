package android.content;
public class ClipboardManager {
 public ClipData clip;
 public int reads;
 public Runnable change;
 public ClipData getPrimaryClip(){
  reads++;if(change!=null)change.run();return clip;
 }
}
