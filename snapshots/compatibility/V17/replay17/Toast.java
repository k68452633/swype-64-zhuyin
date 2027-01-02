package android.widget;
import android.content.Context;
public class Toast {
 public static int shown;
 public void show(){shown++;}
 public static Toast makeText(Context c,CharSequence t,int d){return new Toast();}
}
