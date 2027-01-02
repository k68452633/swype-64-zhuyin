package tw.nine;
import android.view.*;
import java.io.*;
public class Replay extends View implements Tap.Board {
 StringBuilder sent=new StringBuilder();
 public int nineGroup(int x,int y){
  if(y<0||x<0||x>=360||y>=240)return -1;
  if(y>=180)return x>=240?Tap.group(" ",new int[]{32}):0;
  return (y/60)*3+x/120+1;
 }
 public void nineLight(int x,int y){}
 public void nineSend(int x,int y,long t){
  int g=nineGroup(x,y);
  if(y>=180&&x>=240)sent.append(' ');
  else if(g>=0&&g<10){sent.append(g);Local.append(""+g);}
  else sent.append('!');
 }
 void reset(){Tap.clear();Local.input="";Local.update();sent.setLength(0);}
 void event(long t,int a,int k,int... pts){if(!Tap.route(this,new MotionEvent(t,a,k,pts)))throw new AssertionError();}
 void pair(int a,int b,int overlap,boolean reverse){
  int x=a==0?180:60+120*((a+2)%3),y=a==0?210:30+60*((a-1)/3);
  int u=b==0?180:60+120*((b+2)%3),v=b==0?210:30+60*((b-1)/3);
  event(0,0,0,7,x,y);
  if(overlap<=0){
   event(70,1,0,7,x,y);event(70-overlap,0,0,3,u,v);event(140-overlap,1,0,3,u,v);
  }else{
   event(70-overlap,5,1,7,x,y,3,u,v);
   event(69,2,0,7,x,y,3,u,v);
   event(70,6,reverse?1:0,7,x,y,3,u,v);
   if(reverse)event(140-overlap,1,0,7,x,y);else event(140-overlap,1,0,3,u,v);
  }
 }
 void chain(){
  reset();event(0,0,0,1,60,150);event(50,5,1,1,60,150,5,180,30);
  event(70,6,0,1,60,150,5,180,30);event(100,5,1,5,180,30,1,180,150);
  event(120,6,0,5,180,30,1,180,150);event(150,5,1,1,180,150,5,181,150);
  event(170,6,0,1,180,150,5,181,150);event(220,1,0,5,181,150);
 }
 void edges(){
  reset();event(0,0,0,4,60,150);event(30,5,1,4,60,150,9,180,30);
  event(40,3,0,4,60,150,9,180,30);check(sent.length()==0);
  event(50,0,0,0,180,150);event(85,1,0,0,180,150);check(sent.toString().equals("8"));
  reset();event(0,0,0,4,60,150);event(30,5,0,8,180,30,4,60,150);
  event(50,5,2,4,60,150,8,180,30,12,180,150);
  event(67,6,1,8,180,30,12,180,150,4,60,150);
  event(73,6,0,4,60,150,8,180,30);event(95,1,0,8,180,30);check(sent.toString().equals("728"));
  reset();event(0,0,0,7,60,150);event(20,5,1,7,60,150,8,180,30);
  event(40,6,1,7,60,150,8,180,30);event(60,5,1,7,60,150,8,180,150);
  event(90,6,0,7,60,150,8,180,150);event(120,1,0,8,180,150);check(sent.toString().equals("728"));
  reset();event(0,0,0,7,60,150);event(20,5,1,7,60,150,8,180,30);
  event(25,6,0,7,60,150,8,180,30);event(45,1,0,8,180,-5);check(sent.toString().equals("7"));
  reset();event(0,0,0,1,180,150);event(18,5,1,1,180,150,8,300,210);
  event(48,6,1,1,180,150,8,300,210);event(53,1,0,1,180,150);check(sent.toString().equals("8 "));
  reset();event(0,0,0,1,60,150);event(30,2,0,1,120,150);
  event(42,5,1,1,120,150,2,180,30);event(56,6,1,1,120,150,2,180,30);event(82,1,0,1,120,150);
  check(sent.length()==0);
  reset();event(0,0,0,1,60,150);event(30,5,1,1,60,150,2,180,30);Tap.clear();
  event(55,6,1,1,60,150,2,180,30);event(70,1,0,1,60,150);check(sent.length()==0);
  System.out.println("Cancel, 3 IDs, reordering, ID reuse, outside release, space, active swipe and reset OK.");
 }
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Tap.simple=true;Local.enabled=true;Local.alpha=false;
  Local.engine=new ZhuyinEngine(new InputStreamReader(new FileInputStream("app/src/main/assets/lexicon.tsv"),"UTF-8"));
  Replay r=new Replay();boolean baseline=args.length>0&&args[0].equals("baseline");
  int ok=0,total=0;
  for(int dt:new int[]{-1,1,10,30,60})for(boolean rev:new boolean[]{false,true}){
   if(dt<0&&rev)continue;
   int good=0;
   for(int a=0;a<10;a++)for(int b=0;b<10;b++){
    r.reset();r.pair(a,b,dt,rev);total++;
    if(r.sent.toString().equals(""+a+b)&&Local.input.equals(""+a+b)){good++;ok++;}
   }
   System.out.println("overlap="+dt+"ms reverseLift="+rev+" correct="+good+"/100");
   check(good==((baseline&&dt>0)?0:100));
  }
  System.out.println("Total pairs "+ok+"/"+total);
  r.reset();r.pair(7,2,10,false);System.out.println("7+2 -> "+r.sent);check(r.sent.toString().equals(baseline?"7":"72"));
  r.chain();System.out.println("7288 chain -> "+r.sent+" / "+Local.choices.get(0).word());
  if(!baseline){check(r.sent.toString().equals("7288")&&Local.choices.get(0).word().equals("你好"));r.edges();}
 }
}
