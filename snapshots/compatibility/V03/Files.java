package tw.nine;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.util.*;
public class Files extends Activity {
 boolean zh,save;
 void done(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();finish();}
 protected void onCreate(Bundle b){
  super.onCreate(b);zh=getIntent().getBooleanExtra("zh",true);save=getIntent().getBooleanExtra("save",false);
  setTitle((zh?"注音":"英文")+"個人詞典");
  if(b!=null)return;
  Intent i=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(save?"text/plain":"*/*");
  if(save)i.putExtra(Intent.EXTRA_TITLE,zh?"Swype-zh.tsv":"Swype-en.txt");
  try{startActivityForResult(i,1);}catch(Exception e){done("無法開啟檔案選擇器");}
 }
 protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);
  if(result!=RESULT_OK||data==null||data.getData()==null){Bar.export=null;finish();return;}
  try{
   if(save){
    if(Bar.export==null)throw new IOException();
    try(BufferedWriter w=new BufferedWriter(new OutputStreamWriter(getContentResolver().openOutputStream(data.getData(),"wt"),"UTF-8"))){
     for(String line:Bar.export){w.write(line);w.newLine();}
    }
    done("已匯出 "+Bar.export.size()+" 筆");Bar.export=null;
   }else{
    LinkedHashSet<String> words=new LinkedHashSet<>();
    try(Reader r=new InputStreamReader(getContentResolver().openInputStream(data.getData()),"UTF-8")){
     StringBuilder buf=new StringBuilder();int ch;
     while((ch=r.read())!=-1){if(buf.length()>=4194304)throw new IOException();buf.append((char)ch);}
     for(String s:buf.toString().replace("\ufeff","").split("\r?\n")){
      if(s.trim().isEmpty())continue;
      String[] p=s.split("\t",-1);
      if(s.contains("\u0000")||s.contains("\ufffd")||p.length>(zh?2:1)||p[0].trim().isEmpty()||p[0].length()>(zh?32:64)||(p.length>1&&p[1].length()>112))throw new IOException();
      words.add(zh&&p.length==1?s+"\t":s);
     }
    }
    if(words.isEmpty())throw new IOException();
    Bar.pendingZh=zh;Bar.pending=new ArrayList<>(words);Bar.refresh();
    done("已讀取 "+words.size()+" 筆，請回到同語言鍵盤按「寫入」，長按可取消。");
   }
  }catch(Exception e){Bar.export=null;done(save?"匯出失敗":"讀取失敗，請檢查 UTF-8 格式及檔案大小");}
 }
}
