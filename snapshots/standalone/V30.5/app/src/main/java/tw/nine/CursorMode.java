package tw.nine;

enum CursorMode {
 FIRST("自動選取第一候選字","在原位置輸出首選，游標留在點選處。"),
 CLEAR("清除未選定的注音","只移除這次還沒選字的注音。"),
 SAVE("暫存未完成的注音","點工具列的暫存注音，在目前游標處繼續。開始打字或離開欄位就會清除。"),
 FOLLOW("注音跟隨游標","將組字移到新位置，繼續選字。若選取一段文字，會先暫存注音。"),
 UNDO("自動選字並允許復原","在原位置輸出首選。15 秒內點彎箭頭，回到原位置重新選字。"),
 ORIGINAL("維持原本行為","結束組字，保留原位置的注音文字。");

 final String label,detail;
 CursorMode(String label,String detail){this.label=label;this.detail=detail;}
 static CursorMode read(String name){
  for(CursorMode m:values())if(m.name().equals(name))return m;
  return FOLLOW;
 }
}
