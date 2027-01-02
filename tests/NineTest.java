package tw.nine;
import java.util.*;
public class NineTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] unused){
  String[][] rows=KeyPanel.NUMBERS;
  check(rows.length==4);
  String[] expected={",123delete","-456切換","☺789mic","中%0.enter"};
  for(int i=0;i<rows.length;i++){
   check(String.join("",rows[i]).equals(expected[i]));
   int[] widths=i==3?KeyPanel.LAST_WIDTHS:KeyPanel.NUM_WIDTHS;
   check(rows[i].length==widths.length&&Arrays.stream(widths).sum()==100);
   int x=0;
   for(int j=0;j<widths.length;j++){
    if(j>=widths.length-4)check(x==23+21*(j-widths.length+4));
    x+=widths[j];
   }
  }
  check(Voice.allowed(1)&&Voice.allowed(2)&&Voice.allowed(3));
  for(int t:new int[]{0,18,129,145,225})check(!Voice.allowed(t));
  check(Voice.rank("keyboard","zh-TW","zh-TW")<0);
  check(Voice.rank("voice","zh_TW","zh-TW")>Voice.rank("voice","en_US","zh-TW"));
  check(Voice.rank("voice","zh-Hant-TW","zh-TW")>Voice.rank("voice","zh_CN","zh-TW"));
  check(Voice.rank("voice","en_US","en-US")>Voice.rank("voice","zh_TW","en-US"));
  check(!Voice.ready());Voice.clear();check(!Voice.current(Voice.serial-1));
  System.out.println("Numeric layout: 4 rows, 10 digits plus comma, minus, percent and decimal aligned, return key and all actions OK. Voice locale ranking, stale token and password guards OK.");
 }
}
