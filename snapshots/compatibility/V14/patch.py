from pathlib import Path as P
import re,xml.etree.ElementTree as E
root=P('src')
def write(path,s): (root/path).write_text(s)
def read(path):return (P('base')/path).read_text()
m=read('AndroidManifest.xml').replace('package="com.nuance.swype.oppo"','package="com.nuance.swype.oppo.nine"').replace('android:label="@string/ime_name" android:name="com.nuance.swype.input.IME"','android:label="Swype 九鍵測試" android:name="com.nuance.swype.input.IME"').replace('android:label="@string/swype_for_OPPO"','android:label="Swype 九鍵測試"').replace('</application>','<activity android:name="tw.nine.Files" android:exported="false" android:theme="@android:style/Theme.Material.Light.Dialog.Alert" /></application>')
m=re.sub(r' *<uses-permission android:name="android.permission.(?!VIBRATE|WAKE_LOCK|ACCESS_NETWORK_STATE)[^"]+"/>','',m)
write('AndroidManifest.xml',m)
write('apktool.yml',read('apktool.yml').replace('minSdkVersion: 9','minSdkVersion: 21').replace('targetSdkVersion: 21','targetSdkVersion: 24').replace('1081600','1081601').replace('.38724','.38724-nine1'))
for f in root.glob('assets/languagelist*.xml'):
 f.write_text("""<?xml version="1.0" encoding="utf-16"?>
<InputMethods defaultLanguage="Chinese_TW">
 <Language language="English" enabled="true"/>
 <Language language="Chinese_TW" enabled="true"/>
</InputMethods>""",encoding='utf-16')
for f in root.glob('assets/*db.mp3'):
 if not f.name.startswith(('ENubUN_','ZHTrace_trad_Big5_BPMF','ZHtbUNps_')):f.unlink()
E.register_namespace('ns','http://schemas.android.com/apk/res-auto')
ns='{http://schemas.android.com/apk/res-auto}'
for f in root.glob('res/xml*/inputmethodsconfig.xml'):
 t=E.fromstring(read(f.relative_to(root)))
 for x in list(t):
  lang=x.get(ns+'language','')
  if lang in ['@array/language_English','@array/language_Chinese_TW']:
   if lang.endswith('TW'):x.set(ns+'defaultInputMode','zhuyin_nine_keys')
   for y in list(x):
    if y.get(ns+'inputMode')!='zhuyin_nine_keys':x.remove(y)
  elif x.get(ns+'inputMode')!='QWERTY':t.remove(x)
 E.ElementTree(t).write(f,encoding='utf-8',xml_declaration=True)
for name in ['langfiles','langflavors','langfiles_deprecated']:
 f=root/('res/xml/'+name+'.xml')
 t=E.fromstring(read(f.relative_to(root)))
 for x in list(t):
  if x.get('name') not in ['English','Chinese_TW']:t.remove(x)
  else:
   for y in list(x):
    if y.tag in ['hdb','traceldb1']:x.remove(y)
 E.ElementTree(t).write(f,encoding='utf-8',xml_declaration=True)
for f in root.glob('res/layout*/chinese_candidates.xml'):
 s=read(f.relative_to(root))
 s=re.sub(r'(<com.nuance.swype.input.FunctionBarListView [^>]+/>)',lambda m:m[1].replace('android:layout_weight="1.0"','android:layout_weight="0.0"')+'<tw.nine.Bar android:tag="zh" android:layout_width="match_parent" android:layout_height="match_parent" />',s)
 s=re.sub(r'(<com.nuance.swype.input.chinese.CJKCandidatesListView )','<tw.nine.Bar android:tag="symbols" android:layout_width="wrap_content" android:layout_height="match_parent" />'+r'\1',s)
 f.write_text(s)
f='res/layout/candidates.xml'
write(f,read(f).replace('android:id="@id/candidates" android:layout_width="fill_parent"','android:id="@id/candidates" android:layout_width="0dp" android:layout_weight="1"').replace('</com.nuance.swype.input.WordListViewContainer>','<tw.nine.Bar android:tag="en" android:layout_width="wrap_content" android:layout_height="@dimen/candidates_list_height" /></com.nuance.swype.input.WordListViewContainer>'))
d='smali/com/nuance/swype/input/'
def method(s,name,func):
 a=s.index('.method '+name); b=s.index('.end method',a)
 return s[:a]+func(s[a:b])+s[b:]
def hook(s,name,code):
 return method(s,name,lambda body:body.replace('.prologue','.prologue\n    '+code,1))
def off(s,name):
 return method(s,name,lambda body:body.split('\n')[0]+'\n    .locals 1\n    const/4 v0, 0x0\n    return v0\n')
f=d+'IME.smali'
write(f,hook(read(f),'public onCreate()V','sput-object p0, Ltw/nine/Bar;->ime:Landroid/inputmethodservice/InputMethodService;'))
f=d+'UserPreferences.smali'
write(f,off(read(f),'public final isHandwritingEnabled()Z'))
for file in ['AlphaInputView','chinese/ChineseInputView']:
 f=d+file+'.smali'
 s=hook(read(f),'public startInput(', 'invoke-static {p0}, Ltw/nine/Bar;->start(Ljava/lang/Object;)V')
 if file.startswith('chinese'):
  for sig in ['protected isWriteInputEnabled()Z','private getCurrentInputModeHandwritingOnkeyboardKey(Z)Z']:s=off(s,sig)
  s=hook(s,'public handleCharKey(','''invoke-static {p0, p2, p3}, Ltw/nine/Bar;->key(Ljava/lang/Object;I[I)Z
    move-result v0
    if-eqz v0, :nine_continue
    return-void
    :nine_continue''')
  for sig in ['public handleBackspace(','private clearInlineWord()V','public handleKey(']:
   s=hook(s,sig,'invoke-static {}, Ltw/nine/Bar;->reset()V')
 write(f,s)
for f in root.glob('res/xml*/kbd_keypad_bpmf*.xml'):
 s=read(f.relative_to(root))
 s=re.sub('ns:codes="@integer/keycode_speech"[^>]+/>','ns:codes="6998" ns:keyEdgeFlags="right" ns:keyLabel="切換" />',s)
 f.write_text(s)
f=d+'chinese/ChineseInputView.smali'
write(f,hook((root/f).read_text(),'public handleKey(','''const/16 v0, 0x1b56
    if-ne p1, v0, :nine_normal
    invoke-static {}, Ltw/nine/Bar;->picker()V
    const/4 v0, 0x1
    return v0
    :nine_normal'''))
f=d+'UserPreferences.smali'
write(f,off((root/f).read_text(),'public final isShowVoiceKeyEnabled()Z'))
f='res/values/bools.xml'
write(f,re.sub('(<bool name="(?:dictation_enabled|show_voice_key_default)">)true',r'\1false',read(f)))
f=d+'InputMethods.smali'
write(f,method(read(f),'public static getChineseQwertyModeHardKeyboard(',lambda s:s.replace('"zhuyin_qwerty"','"zhuyin_nine_keys"')))
