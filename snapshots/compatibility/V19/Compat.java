package tw.nine;
import android.app.PendingIntent;
import android.content.*;
import android.os.Build;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
public final class Compat {
 private static Context app;
 private static String stage="尚未啟動",library="尚未載入",failure="";
 private static boolean finished;
 public static void install(Context ctx){
  app=ctx;
  final Thread.UncaughtExceptionHandler prior=Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler(){
   public void uncaughtException(Thread t,Throwable e){
    try{failure=summary(e);saveError();write();}finally{prior.uncaughtException(t,e);}
   }
  });
 }
 private static volatile String step="啟動";
 public static void press(){step="按鍵回饋";}
 public static void touch(){step="觸控事件";}
 public static void key(){step="按鍵分派";}
 public static void symbol(){step="注音候選";}
 public static void engine(){step="組字引擎";}
 public static void draw(){step="繪製候選";}
 public static void release(){step="放開按鍵";}
 private static void saveError(){
  if(app==null)return;
  try(FileOutputStream f=app.openFileOutput("nine-error19",0)){
   String time=new SimpleDateFormat("MM/dd HH:mm:ss",Locale.US).format(new Date());
   f.write(("最近一次例外　"+time+"\n"+stage+" · "+step+failure+"\n").getBytes("UTF-8"));
  }catch(Exception ignored){}
 }
 private static String summary(Throwable e){
  StringBuilder s=new StringBuilder();
  for(int j=0;j<3&&e!=null;j++,e=e.getCause()){
   s.append("\n").append(e.getClass().getSimpleName());
   StackTraceElement[] trace=e.getStackTrace();
   for(int i=0;i<Math.min(12,trace.length);i++){
    StackTraceElement x=trace[i];String name=x.getClassName();
    s.append("\n").append(name.substring(name.lastIndexOf('.')+1)).append('.').append(x.getMethodName()).append(' ').append(x.getLineNumber());
   }
  }
  return s.toString();
 }
 static synchronized void write(){
  if(app==null)return;
  try(FileOutputStream f=app.openFileOutput("nine-state19",0)){
   String time=new SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date());
   f.write((time+"  "+stage+"\n核心　"+library+failure).getBytes("UTF-8"));
  }catch(Exception ignored){}
 }
 public static void boot(){finished=false;failure="";stage="正在啟動服務";write();}
 public static void ready(){stage="服務已啟動";write();}
 public static void loading(){library="載入中";write();}
 public static void loaded(){library="已載入";write();}
 public static void linkFailed(Throwable e){
  String msg=String.valueOf(e.getMessage());
  library="載入失敗";
  for(String part:new String[]{"text relocations","cannot locate symbol","not found","wrong ELF","JNI_ERR","bad ELF","not accessible","has invalid","unexpected e_machine"})
   if(msg.contains(part)){library+=" ("+part+")";break;}
  failure=summary(e);write();
 }
 public static void createView(){if(!finished){stage="建立鍵盤中";write();}}
 public static void startView(){if(!finished){stage="開始輸入中";write();}}
 public static void started(){if(!finished){stage="已完成輸入視窗啟動流程";write();finished=true;}}
 public static String unavailable(android.telephony.TelephonyManager t){return null;}
 public static android.net.wifi.WifiInfo noWifiInfo(android.net.wifi.WifiManager m){return null;}
 static int flags(int f){return Build.VERSION.SDK_INT>=23?f|0x04000000:f;}
 public static PendingIntent getActivity(Context c,int n,Intent i,int f){return PendingIntent.getActivity(c,n,i,flags(f));}
 public static PendingIntent getBroadcast(Context c,int n,Intent i,int f){return PendingIntent.getBroadcast(c,n,i,flags(f));}
 public static PendingIntent getService(Context c,int n,Intent i,int f){return PendingIntent.getService(c,n,i,flags(f));}
}
