package android.content;
public class ClipData {
 public Item item;
 public ClipData(CharSequence text){item=new Item(text);}
 public int getItemCount(){return item==null?0:1;}
 public Item getItemAt(int offset){if(offset!=0)throw new AssertionError();return item;}
 public static class Item {
  final CharSequence text;
  public Item(CharSequence t){text=t;}
  public CharSequence getText(){return text;}
 }
}
