package tw.nine;
import android.view.View;
import android.widget.LinearLayout;

final class Symbols {
 static final String[][] PAGES={
  {"1234567890","@$&_():;\"","☺!#=/+?"},
  {"·™€`^¥«»{}","©®|°[]<>£","¢¡%*\\~¿"}
 };
 static final String[] BOTTOM={"swype","ABC",",","-"," ","'",".","enter"};
 static final int[] WIDTHS={25,25,20,20,40,20,20,30};
 static void show(LinearLayout body,View anchor,int page){
  Suggestions.clear(true);KeyPreview.hide();body.removeAllViews();
  for(int i=0;i<3;i++){
   LinearLayout line=KeyPanel.row(body);
   if(i==1)KeyPanel.space(line,5);
   if(i==2)KeyPanel.key(line,page==0?"page1":"page2","",15,false,()->show(body,anchor,1-page),true);
   String chars=PAGES[page][i];
   for(int j=0;j<chars.length();j++){
    String ch=chars.substring(j,j+1);
    KeyPanel.key(line,ch,"",10,false,()->Local.commit(ch),true);
   }
   if(i==1)KeyPanel.space(line,5);
   if(i==2)KeyPanel.key(line,"delete","",15,false,Local::delete,true);
  }
  LinearLayout bottom=KeyPanel.row(body);
  for(int i=0;i<BOTTOM.length;i++){
   String key=BOTTOM[i];
   KeyPanel.key(bottom,key,"",WIDTHS[i],false,()->{
    switch(key){
     case "swype":Local.dismiss();Bar.picker();break;
     case "ABC":KeyPreview.hide();body.removeAllViews();new KeyPanel.English(body,anchor,false);break;
     case "enter":Local.enter();break;
     default:Local.commit(key);
    }
   },true);
  }
 }
}
