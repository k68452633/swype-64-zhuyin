package android.view;
import android.content.res.Resources;
public class View {
 final Resources res=new Resources();
 public Resources getResources(){return res;}
 public int getPaddingTop(){return 0;} public int getPaddingLeft(){return 0;}
 public int getPaddingRight(){return 0;} public int getPaddingBottom(){return 0;}
 public int getWidth(){return 360;} public int getHeight(){return 240;}
 public boolean postDelayed(Runnable r,long ms){return true;}
 public boolean removeCallbacks(Runnable r){return true;}
 public boolean isShown(){return true;}
}
