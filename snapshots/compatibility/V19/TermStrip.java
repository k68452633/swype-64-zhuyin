package tw.nine;

import android.content.Context;
import android.graphics.Paint;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;

// Measure each entry with the same paint that draws it. The outer strip owns
// scrolling. Individual labels must never hide a suffix inside a fixed box.
final class TermStrip extends HorizontalScrollView {
 private final boolean offer;
 private final Paint sample=new Paint(Paint.ANTI_ALIAS_FLAG);
 private boolean initial=true;
 private int lastWidth=-1,lastHeight=-1;
 TermStrip(Context c,boolean add){
  super(c);offer=add;
  setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  setHorizontalScrollBarEnabled(false);
  setOverScrollMode(OVER_SCROLL_NEVER);
  setSmoothScrollingEnabled(false);
 }
 static int available(int viewport,int position,int used,int plus,int minimum){
  int all=Math.max(1,viewport);
  if(position==0)return Math.max(1,all-plus);
  if(position==1&&all-used>=minimum)return all-used;
  return all;
 }
 static int required(float ink,int pad,int min){
  return Math.max(min,(int)Math.ceil(ink)+2*pad+2);
 }
 static int offset(int viewport,int rawAndPlus){return Math.max(0,rawAndPlus-viewport);}
 private int fit(TextView key,int budget,int height){
  String text=key.getText().toString();
  int pad=Local.dp(getContext(),7),min=Local.dp(getContext(),42);
  sample.set(key.getPaint());
  float sp=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,1,getResources().getDisplayMetrics());
  int upper=Math.max(1,Math.round(20*sp)),lower=Math.min(upper,Math.max(1,Math.round(13*sp)));
  int px=upper,w;
  if(height>0){
   sample.setTextSize(upper);
   Paint.FontMetrics fm=sample.getFontMetrics();
   px=Math.max(1,Math.min(upper,(int)(upper*(height-2)/Math.max(1f,fm.bottom-fm.top))));
  }
  lower=Math.min(lower,px);
  while(true){
   sample.setTextSize(px);
   w=required(sample.measureText(text),pad,min);
   if(w<=budget||px<=lower)break;
   px--;
  }
  key.setTextSize(TypedValue.COMPLEX_UNIT_PX,px);
  key.setPadding(pad,0,pad,0);
  key.getLayoutParams().width=w;
  return w;
 }
 @Override protected void onMeasure(int ws,int hs){
  int width=MeasureSpec.getSize(ws),height=MeasureSpec.getSize(hs);
  if(width>0&&getChildCount()>0&&(width!=lastWidth||height!=lastHeight)){
   lastWidth=width;lastHeight=height;
   LinearLayout row=(LinearLayout)getChildAt(0);
   int used=0,pos=0;
   int add=offer?Local.dp(getContext(),38):0;
   for(int i=0;i<row.getChildCount();i++){
    TextView key=(TextView)row.getChildAt(i);
    if(offer&&i==1){used+=add;continue;}
    int space=available(width,pos,used,add,Local.dp(getContext(),108));
    used+=fit(key,space-1,height)+1;
    pos++;
   }
  }
  super.onMeasure(ws,hs);
 }
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
  super.onLayout(changed,l,t,r,b);
  if(!initial||getWidth()<=0||getChildCount()==0)return;
  LinearLayout row=(LinearLayout)getChildAt(0);
  View last=row.getChildAt(offer?1:0);
  if(last==null||last.getRight()<=0)return;
  initial=false;
  scrollTo(offset(getWidth(),last.getRight()),0);
 }
}
