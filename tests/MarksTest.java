package tw.nine;

import java.util.*;

/** V28: punctuation reorder encode/merge/move invariants. */
public class MarksTest {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 public static void main(String[] args){
  List<String> base=Arrays.asList("，","。","？","！","：","；","、");
  List<String> work=new ArrayList<>(base);

  // Move '、' to top
  int pos=Marks.move(work,6,0);
  check(pos==0&&work.get(0).equals("、")&&work.get(1).equals("，"),"move to top");

  // Move down one step
  pos=Marks.move(work,pos,pos+1);
  check(pos==1&&work.get(0).equals("，")&&work.get(1).equals("、"),"move down");

  // Move up one step
  pos=Marks.move(work,pos,pos-1);
  check(pos==0&&work.get(0).equals("、"),"move up");

  // Move to bottom
  pos=Marks.move(work,pos,work.size()-1);
  check(pos==6&&work.get(6).equals("、"),"move to bottom");

  // Encode & merge round-trip, ignoring unknown/duplicate tokens and preserving missing defaults
  String encoded=Marks.encode(work);
  List<String> restored=Marks.merge(base,encoded);
  check(restored.equals(work),"encode/merge round-trip");

  List<String> partial=Marks.merge(base,"！\t！\tINVALID\t、");
  check(partial.size()==base.size(),"all defaults preserved");
  check(partial.get(0).equals("！")&&partial.get(1).equals("、"),"saved prefix respected");

  List<String> empty=Marks.merge(base,"");
  check(empty.equals(base),"empty saved returns defaults");

  System.out.println("V28 marks: move top/up/down/bottom / encode+merge / dedupe+fallback OK");
 }
}
