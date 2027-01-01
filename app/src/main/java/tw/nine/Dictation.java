package tw.nine;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;
import java.util.ArrayList;

public final class Dictation extends Activity {
 private int ticket;
 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  ticket=getIntent().getIntExtra("ticket",-1);
  if(!Voice.current(ticket)){finish();return;}
  if(saved!=null)return;
  Intent voice=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,getIntent().getStringExtra("lang"))
    .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
  try{startActivityForResult(voice,91);}
  catch(RuntimeException error){
   if(Voice.current(ticket))Voice.clear();
   Toast.makeText(this,"找不到系統語音辨識服務，請啟用語音輸入法。",Toast.LENGTH_LONG).show();
   finish();
  }
 }
 @Override protected void onActivityResult(int code,int status,Intent data){
  super.onActivityResult(code,status,data);
  if(code!=91)return;
  String text=null;
  if(status==RESULT_OK&&data!=null){
   ArrayList<String> list=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
   if(list!=null&&!list.isEmpty())text=list.get(0);
  }
  Voice.result(ticket,text);finish();
 }
}
