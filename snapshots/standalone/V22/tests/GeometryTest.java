package tw.nine;

public class GeometryTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  for(int w:new int[]{320,658,720,1080,1081,1440,2560}){
   for(int h:new int[]{251,458,459,762,950}){
    for(int row=0;row<4;row++)for(int col=0;col<5;col++){
     int k=row<3&&col==0?-1:5*row+col;
     for(int x:new int[]{Geometry.x(w,col),Geometry.x(w,col+1)-1})
      for(int y:new int[]{Geometry.y(h,row),Geometry.y(h,row+1)-1})
       check(Geometry.key(w,h,x,y)==k);
    }
    check(Geometry.key(w,h,-1,0)==-1&&Geometry.key(w,h,0,-1)==-1);
    check(Geometry.key(w,h,w,h-1)==-1&&Geometry.key(w,h,w-1,h)==-1);
   }
  }
  check(Geometry.height(2520,3f,false,100)==762);
  check(Geometry.height(2520,3f,false,60)==610);
  check(Geometry.height(2520,3f,false,180)==953);
  check(Geometry.height(720,3f,true,100)==418);
  System.out.println("Geometry OK: 35 viewports, 2800 cell corners, clipping, height limits.");
 }
}
