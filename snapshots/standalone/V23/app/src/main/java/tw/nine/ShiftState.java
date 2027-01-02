package tw.nine;

// One instance per English panel. Only consecutive Shift taps can lock it.
final class ShiftState {
 static final int DOUBLE_MS=380;
 private boolean upper,locked;
 private long first=-1;
 ShiftState(boolean upper){this.upper=upper;}
 boolean upper(){return upper;}
 boolean locked(){return locked;}
 void interrupt(){first=-1;}
 void tap(long now){
  if(!upper){upper=true;first=now;return;}
  locked=!locked&&first>=0&&now>=first&&now-first<=DOUBLE_MS;
  upper=locked;interrupt();
 }
 String letter(String lower){return upper?lower.toUpperCase(java.util.Locale.ROOT):lower;}
 void typed(){
  interrupt();
  if(!locked)upper=false;
 }
}
