from pathlib import Path
import re,xml.etree.ElementTree as ET
r=Path('src')
p=r/'apktool.yml'
assert 'versionCode: 1081608' in p.read_text()
p.write_text(p.read_text().replace('1081608','1081609').replace('nine8','nine9'))
ns='http://schemas.android.com/apk/res-auto'
ET.register_namespace('ns',ns)
n='{'+ns+'}'
def write(p,tree):
 ET.indent(tree,space='    ')
 tree.write(p,encoding='utf-8',xml_declaration=True)
def mic(k):
 for a in ['altCode','altPreviewIcon','keyboardSettings','keyLabel']:
  k.attrib.pop(n+a,None)
 k.set(n+'codes','6999')
 for a in ('keyIcon','iconPreview'):k.set(n+a,'@drawable/sym_keyboard_speech_mic_jade')
for p in (r/'res/xml').glob('kbd_keypad_bpmf*.xml'):
 t=ET.parse(p); rows=t.getroot().findall('Row')
 assert rows[1][4].get(n+'codes')=='6998'
 k=rows[2][4]
 assert k.get(n+'codes')=='@integer/keycode_swype'
 mic(k)
 write(p,t)
# The forced number editor has no language switching row. Keep password and dialer resources intact.
p=r/'res/xml/kbd_num.xml'
t=ET.parse(p);kbd=t.getroot()
rows=kbd.findall('Row')
delete,swype,enter=rows[2][4],rows[3][0],rows[3][4]
for row in rows:row[:]=[]
for ri,(row,chars) in enumerate(zip(rows,(',123','.456','?789','!*0#'))):
 for col,ch in enumerate(chars):
  k=ET.SubElement(row,'Key')
  k.set(n+'keyContentBaseline','@dimen/key_content_no_baseline')
  k.set(n+'keyWidth','21.5%p')
  k.set(n+'keyLabel',('\\' if ch in '#?' else '')+ch)
  k.set(n+'codes',str(ord(ch)))
  if col==0:k.set(n+'keyEdgeFlags','left')
  k.set(n+'keyBackground','@drawable/btn_keyboard_key'+('_top' if ri==0 else '_mid' if ri==1 else ''))
 right=[delete,ET.Element('Key'),swype,enter][ri]
 if ri==1:
  mic(right);right.set(n+'keyBackground','@drawable/btn_keyboard_action_key')
 right.set(n+'keyWidth','@fraction/default_chinese_keyside_width')
 right.set(n+'keyEdgeFlags','right')
 row.append(right)
write(p,t)
p=r/'smali/com/nuance/swype/input/chinese/ChineseInputView.smali'
s=p.read_text()
old='    :nine_normal\n    invoke-static {}, Ltw/nine/Bar;->reset()V'
assert s.count(old)==1
p.write_text(s.replace(old,'''    :nine_normal
    const/16 v0, 0x1b57
    if-ne p1, v0, :nine_after_voice
    invoke-static {}, Ltw/nine/Local;->voice()V
    const/4 v0, 0x1
    return v0
    :nine_after_voice
    invoke-static {}, Ltw/nine/Bar;->reset()V'''))
p=r/'AndroidManifest.xml'
s=p.read_text().replace('</application>','''<activity android:name="tw.nine.Dictation" android:exported="false" android:excludeFromRecents="true" android:theme="@android:style/Theme.Translucent.NoTitleBar" android:windowSoftInputMode="stateAlwaysHidden" /></application>''')
p.write_text(s)
