from pathlib import Path as P
import re,xml.etree.ElementTree as E
root=P('src')
def change(f,func):
 p=root/f
 p.write_text(func(p.read_text()))
change('apktool.yml',lambda s:s.replace('targetSdkVersion: 24','targetSdkVersion: 33').replace('1081601','1081602').replace('-nine1','-nine2'))
a='{http://schemas.android.com/apk/res/android}'
E.register_namespace('android',a[1:-1])
f=root/'AndroidManifest.xml'
t=E.parse(f)
app=t.find('application')
app.set(a+'extractNativeLibs','true')
app.set(a+'usesCleartextTraffic','false')
for x in app:
 if x.find('intent-filter') is not None:x.set(a+'exported','true' if x.get(a+'name')=='com.nuance.swype.input.IME' else 'false')
E.SubElement(app,'uses-library',{a+'name':'org.apache.http.legacy',a+'required':'false'})
x=E.SubElement(app,'activity',{a+'name':'tw.nine.Status',a+'exported':'true',a+'process':':status',a+'theme':'@android:style/Theme.Material.Light.NoActionBar',a+'windowSoftInputMode':'stateAlwaysHidden|adjustResize'})
y=E.SubElement(x,'intent-filter')
E.SubElement(y,'action',{a+'name':'android.intent.action.MAIN'})
E.SubElement(y,'category',{a+'name':'android.intent.category.LAUNCHER'})
t.write(f,encoding='utf-8',xml_declaration=True)
change('res/xml/method.xml',lambda s:s.replace('@string/settings_activity','tw.nine.Status'))
change('res/values/bools.xml',lambda s:re.sub('(<bool name="(?:auto_import_frequent_contacts_default|enable_connect|connect_[^"]+)">)true',r'\1false',s))
d='smali/com/nuance/swype/input/'
def body(s,sig,fn):
 a=s.index('.method '+sig);b=s.index('.end method',a)
 return s[:a]+fn(s[a:b])+s[b:]
def empty(s,sig):
 return body(s,sig,lambda b:b.split('\n')[0]+'\n    .locals 0\n    return-void\n')
change(d+'SystemState.smali',lambda s:re.sub(r'invoke-virtual \{v1\}, Landroid/telephony/TelephonyManager;->getCallState\(\)I\s+move-result v1','const/4 v1, 0x0',empty(s,'private watchCallState(Z)V')))
change(d+'chinese/ChineseContactsSyncWrapper.smali',lambda s:empty(s,'public static declared-synchronized start('))
for p in (root/'smali').rglob('*.smali'):
 s=p.read_text()
 z=re.sub(r'Landroid/app/PendingIntent;->(getActivity|getService|getBroadcast)\(Landroid/content/Context;ILandroid/content/Intent;I\)',r'Ltw/nine/Compat;->\1(Landroid/content/Context;ILandroid/content/Intent;I)',s)
 z=re.sub(r'invoke-virtual (\{\w+\}), Landroid/telephony/TelephonyManager;->(?:getDeviceId|getLine1Number)\(\)Ljava/lang/String;',r'invoke-static \1, Ltw/nine/Compat;->unavailable(Landroid/telephony/TelephonyManager;)Ljava/lang/String;',z)
 z=re.sub(r'invoke-virtual (\{\w+\}), Landroid/net/wifi/WifiManager;->getConnectionInfo\(\)Landroid/net/wifi/WifiInfo;',r'invoke-static \1, Ltw/nine/Compat;->noWifiInfo(Landroid/net/wifi/WifiManager;)Landroid/net/wifi/WifiInfo;',z)
 if z!=s:p.write_text(z)
change(d+'IMEApplication.smali',lambda s:body(s,'public onCreate()V',lambda b:b.replace('return-void','invoke-static {p0}, Ltw/nine/Compat;->install(Landroid/content/Context;)V\n    return-void')))
def mark(action):return 'invoke-static {}, Ltw/nine/Compat;->'+action+'()V\n    '
def ime(s):
 for signature,action in [('public onCreate()V','boot'),('public onCreateInputView()','createView'),('public onStartInputView(','startView')]:
  s=body(s,signature,lambda b:b.replace('.prologue','.prologue\n    '+mark(action),1))
 s=body(s,'public onCreate()V',lambda b:b.replace('return-void',mark('ready')+'return-void'))
 return body(s,'public onStartInputView(',lambda b:b.replace('return-void',mark('started')+'return-void'))
change(d+'IME.smali',ime)
def core(s):
 s=body(s,'private static loadNativeLibrary(Landroid/content/Context;Ljava/lang/String;)V',lambda b:b.replace('.prologue','.prologue\n    '+mark('loading')).replace('    .line 59','    '+mark('loaded')+'.line 59'))
 return body(s,'private static loadNativeLibrary(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Z',lambda b:b.replace(':catch_2\n    move-exception v3',':catch_2\n    move-exception v3\n    invoke-static {v3}, Ltw/nine/Compat;->linkFailed(Ljava/lang/Throwable;)V'))
change('smali/com/nuance/input/swypecorelib/SwypeCoreLibrary.smali',core)
f=root/'res/xml-v16/method.xml'
u=E.parse(f)
u.getroot().set(a+'settingsActivity','tw.nine.Status')
for x in list(u.getroot()):
 lang=x.get(a+'imeSubtypeLocale')
 if lang not in ['','en_US','zh_CN']:u.getroot().remove(x)
 if lang=='zh_CN':x.set(a+'imeSubtypeLocale','zh_TW')
 if lang=='en_US':x.set(a+'isAsciiCapable','true')
u.write(f,encoding='utf-8',xml_declaration=True)
