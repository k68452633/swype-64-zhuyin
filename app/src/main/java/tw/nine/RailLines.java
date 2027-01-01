package tw.nine;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Hairline separators, painted over existing row boundaries, no layout or hit changes. */
final class RailLines extends LinearLayout {
 private final Paint ink=new Paint();
 RailLines(Context c){super(c);}
 @Override protected void dispatchDraw(Canvas canvas){
  super.dispatchDraw(canvas);
  ink.setColor(Theme.railDivider(getContext()));
  int thickness=Math.max(1,Math.round(getResources().getDisplayMetrics().density*0.5f));
  View previous=null;
  for(int i=0;i<getChildCount();i++){
   View next=getChildAt(i);
   if(next.getVisibility()!=VISIBLE)continue;
   if(previous instanceof TextView&&next instanceof TextView){
    float y=(previous.getBottom()+next.getTop())/2f;
    canvas.drawRect(0,y-thickness/2f,getWidth(),y+thickness/2f,ink);
   }
   previous=next;
  }
 }
}
