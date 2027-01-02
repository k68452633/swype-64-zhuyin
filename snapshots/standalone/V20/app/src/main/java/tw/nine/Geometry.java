package tw.nine;
final class Geometry {
 static final int[] COLUMNS={0,14,38,62,86,100};
 static final int[] CODE={
   -1,49,50,51,8, -1,52,53,54,6998, -1,55,56,57,6999,
   0xfed,0xb7b,48,32,10
 };
 static int x(int w,int c){return (w*COLUMNS[c]+50)/100;}
 static int y(int h,int row){return (h*row+2)/4;}
 static int key(int w,int h,int px,int py){
  if(px<0||py<0||px>=w||py>=h)return -1;
  int col=0,row=0;
  while(col<4&&px>=x(w,col+1))col++;
  while(row<3&&py>=y(h,row+1))row++;
  if(col==0&&row<3)return -1;
  return row*5+col;
 }
 static int height(int screenHeight,float density,boolean landscape,int percent){
  int wanted=Math.round((landscape?176:254)*density*Math.max(80,Math.min(percent,125))/100f);
  return Math.min(wanted,Math.round(screenHeight*(landscape?.58f:.49f)));
 }
}
