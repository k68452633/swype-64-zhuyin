package tw.nine;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.util.Collections;

public class StripTest {
 static final FontRenderContext frc=new FontRenderContext(null,true,true);
 static void check(boolean test){if(!test)throw new AssertionError();}
 static int fit(String text,int viewport,int buttons,float density,float scale,boolean mustFit){
  int budget=TermStrip.available(viewport,0,0,buttons,108)-1;
  int min=Math.round(13*density*scale),width=0;
  for(int px=Math.round(20*density*scale);px>=min;px--){
   Font font=new Font("Dialog",Font.PLAIN,px);
   float ink=(float)font.getStringBounds(text,frc).getWidth();
   int pad=Math.round(7*density);
   width=TermStrip.required(ink,pad,Math.round(42*density));
   check(width>=Math.ceil(ink)+pad*2);
   if(width<=budget)break;
  }
  int edge=width+1+buttons,scroll=TermStrip.offset(viewport,edge);
  check(scroll>=0&&edge-scroll<=viewport);
  if(mustFit)check(scroll==0);
  return scroll;
 }
 public static void main(String[] args){
  String example=args.length>0?args[0]:"demo0907@example.org";
  for(int viewport:new int[]{540,658,720,1080,1440}){
   float density=viewport/360f;
   for(float scale:new float[]{1f,1.2f,1.5f}){
    int plus=Math.round(38*density);
    fit(example,viewport,plus,density,scale,true);
    fit("WWWWWWWWW@example.org",viewport,plus,density,scale,false);
    fit("i.l.i.i.l.9@example.org",viewport,0,density,scale,true);
    int offset=fit(String.join("",Collections.nCopies(254,"W")),viewport,plus,density,scale,false);
    check(offset>0);
    check(TermStrip.available(viewport,1,Math.round(82*density),plus,108)==viewport-Math.round(82*density));
   }
  }
  System.out.println("19 layout math with desktop font: 5 widths x 3 text scales. Example and add key fit, 254 wide letters reach the end, short prefix preserves suggestion room.");
 }
}
