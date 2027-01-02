from pathlib import Path
import re
base=Path('check19/smali/com/nuance/swype/input')
def read(name):return (base/(name+'.smali')).read_text()
assert '->startScrapingServices(' not in read('IME$8')
assert '->handleClose()V' in read('IME$8')
for name in ['startScraperContacts','startScrapingServices','startScraperAndroidDictionary','startSmsCalllogScraperService']:
 method=re.search(r'^\.method [^\n]* '+name+r'\(.*?\.end method',read('IMEApplication'),re.M|re.S).group(0)
 assert 'return-void' in method and 'invoke-' not in method
for f in ['udb/sync/SyncDataProviderManager','chinese/ChineseContactsSyncWrapper']:
 assert '->registerContentObserver(' not in read(f)
assert '->registerContentObserver(' in read('accessibility/SettingsChangeListener')
for fn in ['udbAdd','udbGetNext','dlmAdd','dlmGetNext']:
 assert fn in Path('check19/smali_classes2/tw/nine/Bar.smali').read_text()
print('Verified packaged DEX: contact observer path removed, close handler and manual dictionary APIs retained')
calls=set()
for file in Path('check19/smali').rglob('*.smali'):
 s=file.read_text()
 calls.update(re.findall(r'invoke-static \{[^}]*\}, Ltw/nine/(\w+);->(\S+)',s))
for name,sig in calls:
 text=Path('check19/smali_classes2/tw/nine/'+name+'.smali').read_text()
 assert text.startswith('.class public') and '.method public static '+sig+'\n' in text, (name,sig)
assert ('Local','finish()V') in calls
print(len(calls),'cross-dex static method signatures verified')
from zipfile import ZipFile
with ZipFile('Swype-Nine-test19.apk') as apk:
 assert apk.read('assets/lexicon.tsv')==Path('patch/assets/lexicon.tsv').read_bytes()
 assert apk.read('lib/armeabi/libSwypeCore.so')==Path('src/lib/armeabi/libSwypeCore.so').read_bytes()

# Check the actual shipped bytecode after disassembly, both dex files.
for folder in Path('check19').glob('smali*'):
 for f in folder.rglob('*.smali'):
  assert '->common_getKeyIndexByTap(' not in f.read_text(), f
view=read('InputView')
assert '->getKeyIndexByTap(' not in view
assert '->getKeyIndices(II)I' in view.split('.method public final nineSend')[1].split('.end method')[0]
assert '->isInside(II)Z' in view.split('.method protected getKeyIndices(II)I')[1].split('.end method')[0]
print("No calls to common_getKeyIndexByTap across packaged DEX files")

# Small interpreter restricted to the two hit-test methods from this signed build.
import xml.etree.ElementTree as ET
def parse(text,method):
 lines=text.split('.method '+method+'\n',1)[1].split('.end method',1)[0].splitlines()
 code=[];labels={}
 for s in lines:
  s=s.strip()
  if not s or s[0] in '.#':continue
  if s.startswith(':'):labels[s]=len(code);continue
  code.append(s.replace(',','').replace('{','').replace('}','').split())
 return code,labels
lookup=parse(view,'protected getKeyIndices(II)I')
inside=parse(read('KeyboardEx$Key'),'public isInside(II)Z')
def run(program,obj,x,y):
 code,labels=program
 r=dict(p0=obj,p1=x,p2=y)
 pc=0
 for _ in range(1500):
  if code[pc][0]=="return-void":return
  op,a,*args=code[pc];pc+=1
  if op=='return':return r[a]
  if op=='goto':pc=labels[a];continue
  if op.startswith('if-'):
   c=op[3:];v=r[a]
   if c in ('eqz','nez'):take=(v is None or v==0)==(c=='eqz')
   else:
    z=r[args[0]]
    take={'ne':v!=z,'eq':v==z,'lt':v<z,'gt':v>z,'ge':v>=z,'le':v<=z}[c]
   if take:pc=labels[args[-1]]
  elif op.startswith('iget'):r[a]=r[args[0]][args[1].split('->')[1].split(':')[0]]
  elif op=='array-length':r[a]=len(r[args[0]])
  elif op=='aget-object':r[a]=r[args[0]][r[args[1]]]
  elif op.startswith('const/'):r[a]=int(args[0],0)
  elif op=='move':r[a]=r[args[0]]
  elif op=='invoke-virtual':
   assert args[-1].endswith('->isInside(II)Z')
   result=run(inside,r[a],r[args[0]],r[args[1]])
  elif op=='move-result':r[a]=result
  elif op=='add-int/2addr':r[a]+=r[args[0]]
  elif op=='add-int/lit8':r[a]=r[args[0]]+int(args[1],0)
  elif op=='and-int/lit8':r[a]=r[args[0]]&int(args[1],0)
  else:raise ValueError(op)
 raise AssertionError('hit-test loop')
n='{http://schemas.android.com/apk/res-auto}'
res=Path('src/res')
kbd=ET.parse(res/'xml/kbd_keypad_bpmf.xml').getroot()
fac={e.get('name'):float(e.text.rstrip('%p'))/100 for e in ET.parse(res/'values/fractions.xml').getroot()}
nums={e.get('name'):int(e.text,0) for e in ET.parse(res/'values/integers.xml').getroot() if e.get('name','').startswith('keycode_')}
seen=0
for w,h in [(320,48),(658,114),(1080,156),(1920,105)]:
 keys=[];codes=[]
 for j,row in enumerate(kbd):
  offset=0
  for k in row:
   left=round(w*offset)
   offset+=fac[k.get(n+'keyWidth',kbd.get(n+'keyWidth')).split('/')[-1]]
   right=round(w*offset)
   edge={'left':1,'right':2,None:0}[k.get(n+'keyEdgeFlags')]+{'top':4,'bottom':8,None:0}[row.get(n+'rowEdgeFlags')]
   keys.append(dict(x=left,y=j*h,width=right-left,height=h,visible=1,edgeFlags=edge))
   c=k.get(n+'codes').split(',')[0]
   codes.append(nums[c.split('/')[-1]] if c.startswith('@integer/') else int(c,0))
 assert codes==[63,49,50,51,8,63,52,53,54,6998,63,55,56,57,6999,0xfed,0xb7b,48,32,10]
 for i,k in enumerate(keys):
  for dx in (0,k['width']//2,k['width']-1):
   for dy in (0,h//2,h-1):
    assert run(lookup,dict(mKeys=keys),k['x']+dx,k['y']+dy)==i
    seen+=1
  k['visible']=0
  assert run(lookup,dict(mKeys=keys),k['x']+1,k['y']+1)==-1
  k['visible']=1
 for arr in (None,[],[None]):
  assert run(lookup,dict(mKeys=arr),1,1)==-1
print('Packaged hit testing:',seen,'center, edge and corner checks, plus hidden, empty and null keys OK')

import subprocess
def tool(name,*args):
 return subprocess.check_output(['android-15/'+name,*args],text=True)
apk='Swype-Nine-test19.apk'
xml=tool('aapt','dump','xmltree',apk,'res/layout/chinese_ver_candidates_list_container.xml')
assert xml.index('E: tw.nine.ReadingRail')<xml.index('E: com.nuance.swype.input.chinese.VerCandidatesListView')
d=Path('check19/smali_classes2/tw/nine')
rail=(d/'ReadingRail.smali').read_text()
assert '.method public constructor <init>(Landroid/content/Context;Landroid/util/AttributeSet;)V' in rail
assert '->chooseReading(Ljava/lang/String;)V' in rail and '->setTone(C)V' in rail
local=(d/'Local.smali').read_text()
assert '->refreshRails()V' in local and '->readings(' in local
assert "versionCode='1081619'" in tool('aapt','dump','badging',apk)
tool('zipalign','-c','4',apk)
print('ReadingRail packaged and connected to the reading filter, tones and original punctuation list')
# Inspect the signed patch, including the service-to-editor interface and press path.
assert '.implements Ltw/nine/Preedit$Editor;' in read('IME')
assert '.method public final nineConnection()Landroid/view/inputmethod/InputConnection;' in read('IME')
assert '->selection(IIII)Z' in read('IME')
assert '->setComposingText(Ljava/lang/CharSequence;I)Z' in (d/'Preedit.smali').read_text()
assert '->nineLight(II)V' in (d/'Tap.smali').read_text()
assert '->postDelayed(' in (d/'Tap.smali').read_text()
assert '0x3f99999a' in read('UserPreferences').split('.method public final getKeyboardScalePortrait()F')[1].split('.end method')[0]
assert '0x3f99999a' not in read('UserPreferences').split('.method public final getKeyboardScaleLandscape()F')[1].split('.end method')[0]
assert '->pressed:Z' in read('KeyboardViewEx')
assert '.method public abstract nineLight(II)V' in (d/'Tap$Board.smali').read_text()
light=parse(view,'public final nineLight(II)V')
def illuminate(obj,x,y):
 code,labels=light
 r=dict(p0=obj,p1=x,p2=y);pc=0
 for _ in range(50):
  if code[pc][0]=="return-void":return
  op,a,*args=code[pc];pc+=1
  if op=='return-void':return
  if op=='if-ltz':
   if r[a]<0:pc=labels[args[-1]]
  elif op=='if-eqz':
   if not r[a]:pc=labels[args[-1]]
  elif op=='if-eq':
   if r[a]==r[args[0]]:pc=labels[args[-1]]
  elif op.startswith('const/'):r[a]=int(args[0],0)
  elif op=='iget-object':r[a]=r[args[0]]['nineLit']
  elif op.startswith('iput'):r[args[0]][args[1].split('->')[1].split(':')[0]]=r[a]
  elif op=='invoke-virtual':
   name=args[-1].split('->')[1].split('(')[0]
   if name=='getKeyIndices':result=run(lookup,obj,x,y)
   elif name=='getKey':result=obj['mKeys'][r[args[0]]]
   elif name=='invalidateKey':obj['redraw'].append(r[args[0]])
   else:raise ValueError(name)
  elif op.startswith('move-result'):r[a]=result
  else:raise ValueError(op)
 raise AssertionError()
board={'mKeys':keys,'nineLit':0,'redraw':[]}
for k in keys:
 illuminate(board,k['x']+1,k['y']+1)
 assert [key for key in keys if key.get('pressed')]==[k]
 illuminate(board,k['x']+2,k['y']+2)
 assert board['redraw'][-1] is k
illuminate(board,-1,-1)
assert not any(key.get('pressed') for key in keys) and len(board['redraw'])==40
pack=tool('aapt','dump','resources',apk)
artwork=['btn_keyboard_key_pressed_jade','btn_keyboard_action_key_normal_jade','btn_keyboard_key_normal_jade','keyboard_swype_logo_jade','keyboard_background_jade','sym_keyboard_return_jade','sym_keyboard_delete_jade','sym_keyboard_shift_jade','sym_keyboard_shifted_jade','sym_keyboard_speech_mic_jade']
for name in artwork:assert 'drawable/'+name in pack,name
print("Press, drag and release across all keys, portrait scale, input connection, Jade assets OK")
# Verify the final layout, independent switch/mic codes and both Android voice paths.
for fn in ('kbd_keypad_bpmf','kbd_keypad_bpmf_tablet'):
 xml=tool('aapt','dump','xmltree',apk,'res/xml/'+fn+'.xml')
 rows=xml.split('E: Row (line=')[1:]
 assert len(rows)==4 and '0x1b56' in rows[1] and '切換' in rows[1]
 assert '0x1b57' in rows[2] and '0x7f020450' in rows[2]
 assert '0x7f0b002a' not in rows[2]
numeric=tool('aapt','dump','xmltree',apk,'res/xml/kbd_num.xml')
assert ''.join(re.findall(r'ns:keyLabel\(.*?\)="(.)"',numeric))==',123.456?789!*0#'
assert numeric.count('E: Row (line=')==4 and numeric.count('E: Key (line=')==20
assert '0x1b57' in numeric.split('E: Row (line=')[2]
manifest=tool('aapt','dump','xmltree',apk,'AndroidManifest.xml')
assert 'android.permission.RECORD_AUDIO' not in manifest and 'android.permission.INTERNET' not in manifest
assert 'android:exported(0x01010010)=(type 0x12)0x0' in manifest.split('"tw.nine.Dictation"',1)[1].split('E: ')[0]
assert '0x1b57' in local and '->voice()V' in local and 'zh-TW' in local
assert '->switchInputMethod(' in (d/'Voice.smali').read_text()
assert 'android.speech.action.RECOGNIZE_SPEECH' in (d/'Dictation.smali').read_text()
assert '->voice()V' in read('chinese/ChineseInputView')
panel=(d/'KeyPanel.smali').read_text()
assert '->digits(' in panel and '->numberKey(' in panel and '->voice()V' in panel and '123⌫' not in panel
print('Signed APK: independent mic, picker, four-row digits, voice IME and system activity verified.')
assert 'drawable/sym_keyboard_shiftlocked_jade' in pack
eng=(d/'KeyPanel$English.smali').read_text()
assert 'sym_keyboard_shiftlocked_jade' in eng and '->tap(J)V' in eng and '->typed()V' in eng
assert '->uptimeMillis()J' in eng and '->setColorFilter(I)V' in eng
grid=(d/'CandidatePanel.smali').read_text()
rows=(d/'CandidatePanel$Rows.smali').read_text()
import json
labels={json.loads(x) for x in re.findall(r'const-string(?:/jumbo)? [vp]\d+, (".*")',local)}
assert {'展開選字清單','收合選字清單','›','×'} <= labels and '聲調' not in labels
assert 'Ltw/nine/CandidatePanel;->close()V' in local
assert '->expandedForPick(' in grid and '->showAsDropDown(' in grid and '->setAdapter(' in grid
assert '->select(Ltw/nine/ZhuyinEngine$Choice;)V' in rows and '->consumed()I' in local
assert '->setTone(C)V' in rail
print("English live Shift toggle, caps artwork, expandable candidate list, selection and left rail verified in packaged DEX.")
# v11 - check the shipped dex, keys and private preference paths
expected=['ㄅㄉㄚ','ㄍㄐㄞㄧ','ㄓㄗㄢㄦ','ㄆㄊㄛ','ㄎㄑㄟㄨ','ㄔㄘㄣ','ㄇㄋㄜㄝ','ㄏㄒㄠㄩ','ㄕㄙㄤㄥ','ㄈㄌㄡㄖ']
for name in ('kbd_keypad_bpmf','kbd_keypad_bpmf_tablet'):
 xml=tool('aapt','dump','xmltree',apk,'res/xml/'+name+'.xml')
 assert 'ns:altKeyLabel(' not in xml
 assert re.findall(r'ns:popupCharacters\(.*?\)="([^"]+)"',xml)==expected
tap=(d/'Tap.smali').read_text()
strip=(d/'PhoneticStrip.smali').read_text()
swipe=(d/'Swipe.smali').read_text()
learn=(d/'Learning.smali').read_text()
symbols=(d/'Symbols.smali').read_text()
assert '->nineGroup(II)I' in tap and '.method public final nineGroup(II)I' in view
assert 'Ltw/nine/Tap;->group(' in view and '->getKeyIndices(II)I' in view.split('.method public final nineGroup')[1].split('.end method')[0]
assert all(x in tap for x in ('PhoneticStrip;->show','PhoneticStrip;->highlight','Local;->direct','Swipe;->move'))
assert '->setTouchable(Z)V' in strip and '->showAsDropDown(' in strip
assert '->symbolsForSingleKey(' not in (local+rows+(d/'ZhuyinEngine.smali').read_text())
assert 'Ltw/nine/Swipe;->rail(' in read('chinese/VerCandidatesListContainer')
assert 'Ltw/nine/Swipe$Pad;' in panel and '->sendKeyEvent(' in swipe
assert 'Ltw/nine/Symbols;->show(' in eng and 'Ltw/nine/KeyPanel$English;-><init>(' in symbols
for art in ['sym_keyboard_sym_etching_1_jade','sym_keyboard_sym_etching_2_jade','keyboard_emoticon_primary_jade']:
 assert art in panel and 'drawable/'+art in pack
assert '->remember(' in local and '->rank(' in local and '->allowed(II)Z' in learn
assert '->getSharedPreferences(' in learn and '->putLong(' in learn and '->putString(' not in learn
assert '->getTextBeforeCursor(' not in learn and '->getTextAfterCursor(' not in learn
settings=(d/'DictionaryActivity.smali').read_text()
assert 'Learning;->clear()V' in settings and 'Learning;->enable(Z)V' in settings
assert 'android:allowBackup(0x01010280)=(type 0x12)0x0' in manifest
print("Signed v19: phone/tablet hints, 37 hold symbols, swipe paths, page toggle, learning and controls OK")
# Check the new paths in the final signed APK.
repeat=(d/'RepeatDelete.smali').read_text()
press=(d/'RepeatDelete$Press.smali').read_text()
assert '->start(Landroid/view/View;Ljava/lang/Runnable;)' in tap
assert '->end(Z)Z' in tap and 'RepeatDelete;->bind(' in panel
assert '->postDelayed(' in repeat and '->removeCallbacks(' in repeat and '->isAttachedToWindow(' in repeat
assert '->repeated:Z' in press and '->ended:Z' in press
assert '->cancelAll()V' in local and '->deleteSurroundingTextInCodePoints(II)Z' in local
assert '->setOnTouchListener(' in repeat and '->performClick()Z' in (d/'RepeatDelete$1.smali').read_text()
voice=(d/'Voice.smali').read_text()
render=voice.split('.method static render(',1)[1].split('.end method',1)[0]
strings={json.loads(x) for x in re.findall(r'const-string(?:/jumbo)? [vp]\d+, (".*")',voice)}
assert '插入語音' not in strings and '取消' in strings
source=re.search(r'sget-object (v\d+), Ltw/nine/Voice;->transcript:',render).group(1)
assert ', '+source+'}, Landroid/widget/TextView;->setText(' in render
assert 'HorizontalScrollView;->setFillViewport' in render and '->setOnClickListener(' in render
assert '->commit(' in voice and '->ready()Z' in voice and '->current(I)Z' in voice
assert '->languageLabel()' in local and '->canOpenDigits()Z' in local and '->setEnabled(Z)' in local
assert '->setClickable(Z)' in local and '->fill(' in local and '->setOnDismissListener(' in local
op=local.split('.method static open(',1)[1].split('.end method',1)[0]
arg=re.search(r'invoke-virtual \{[vp]\d+, ([vp]\d+)\}, Landroid/widget/PopupWindow;->setOutsideTouchable',op).group(1)
assert re.findall(r'const/4 '+arg+r', (\S+)',op.split('->setOutsideTouchable')[0])[-1]=='0x0'
print("Signed v19: repeat in both event paths, voice transcript bound to scrollable TextView, cancel, mode and popup checks OK")
# v13 - overlap is handled before the legacy Gate ignores other pointer IDs.
over=(d/'Rollover.smali').read_text()
assert 'Ltw/nine/Rollover;->event(' in tap and 'Ltw/nine/Rollover;->down(' in tap
assert '->getPointerId(' in over and '->findPointerIndex(' in over and '->nineSend(IIJ)V' in over
assert '->postDelayed(' not in over and '->nineLight(' in over
assert not (d.parents[1]/'android/view/MotionEvent.smali').exists()
assert '->send(Landroid/view/View;ILjava/lang/CharSequence;)Z' in view
print('Signed v19: pointer ID dispatch, ordered send, no delay in overlap queue, no replay stubs in app OK')
q=(d/'QuickAdd.smali').read_text()
assert 'Ltw/nine/QuickAdd;->record(' in local and 'Ltw/nine/QuickAdd;->render(' in local
assert 'Ltw/nine/DictionaryStore;->addFirst(' in q and 'Ltw/nine/PhraseDraft;->add(' in q
assert '➕' in ''.join(json.loads(x) for x in re.findall(r'const-string(?:/jumbo)? [vp]\d+, (".*")',q))
assert '->expandedForPick(' in (d/'CandidatePanel.smali').read_text()
assert '->isPersonal(' in (d/'Learning.smali').read_text()
print('Signed v19: manual choices, plus, dictionary write, prefix picker and personal priority verified')
# v15 inspect the actual signed resources and the rendering path.
res=tool('aapt','dump','--values','resources',apk)
arr=re.search(r'^\s+resource 0x[0-9a-f]+ [^ ]+:array/chinese_symbol:.*?Count=(\d+)\n((?:\s+#[^\n]+\n)+)',res,re.M|re.S)
expected=list("，。？！：；、「」『』‘’“”（）［］【】〖〗〔〕〘〙〈〉《》·.…")+["……","〜","—","——","﹏"]
assert arr and int(arr[1])==len(expected)==39
assert re.findall(r'\(string\d+\) "(.*?)"',arr[2])==expected
assert '->punctuation(' in read('chinese/ChineseInputView$10')
draw=read('KeyboardViewEx').split('.method protected drawKey(',1)[1].split('.end method',1)[0]
alt=draw.split('->displaysAltSymbol(',1)[1].split('->getAltLabel(',1)[0]
target=re.search(r'if-eqz v5, (:\w+)',alt)[1]
assert '->codes:[I' in alt and '0x20' in alt and '0xfed' in alt and alt.count('if-eq v0, v5, '+target)==2
import ast
def literals(s):return {ast.literal_eval(x) for x in re.findall(r'const-string(?:/jumbo)? [vp]\d+, (".*")',s)}
assert not {'⧉','TW','EN'} & literals(eng+symbols)
assert all(x in local for x in ['-0x151516','-0xff71b5','-0x313132','->rightMargin:I'])
assert 'COLS:I = 0x4' in grid and 'LINES:I = 0x5' in grid and '×' in literals(grid) and '->side(' in grid
preview=(d/'KeyPreview.smali').read_text()
assert '->setOnTouchListener(' in preview and '->setTouchable(' in preview and '->showAsDropDown(' in preview
assert 'KeyPreview;->bind(' in panel and 'KeyPreview;->alternate(' in eng and 'KeyPreview;->hide(' in symbols and 'KeyPreview;->hide(' in local
print('Signed v19: 39 ordered punctuation items, secondary label suppression, candidate colors/dividers, four columns, close rail and key preview OK')
# v16: no English mic, local text services, prediction controls and assets.
bottom=panel.split('.method static constructor <clinit>()V')[1].split('->LABELS:')[0]
assert '"mic"' not in bottom and '"?123"' in bottom
assert 'en-US' not in panel+eng and 'KeyPanel;->voice()' not in eng
assert 'Ltw/nine/Suggestions;->letter(' in eng and '->voice()V' in panel
sg=(d/'Suggestions.smali').read_text()
wb=(d/'WordBuffer.smali').read_text()
assert '->accepted(' in local and '->render(Ltw/nine/Bar;)Z' in local
assert '->predicting()Z' in grid and 'Suggestions;->pick(' in rows
assert 'Spell;->suggest(' in sg and 'NextWords;->suggest(' in sg and '->execute(' in sg
assert '->getTextBeforeCursor(' in wb and '->setComposingText(' in wb and '->deleteSurroundingText' not in wb
assert not (d/'CheckSuggestions.smali').exists()
with ZipFile(apk) as z:
 for name in ('english16.tsv','next16.tsv','prediction-notices.txt','Tatoeba-credits.txt'):
  assert z.read('assets/'+name)==Path('patch/assets/'+name).read_bytes()
 assert len(z.read('assets/english16.tsv').splitlines())==82774
 assert len(z.read('assets/next16.tsv').splitlines())==22994
print('Signed v19: English bottom row, Chinese voice, predictions, local dictionary files, English replacement and offline manifest OK.')
# v18: retained rail and paste, no font assets or previous extended characters.
layout=tool('aapt','dump','xmltree',apk,'res/layout/chinese_ver_candidates_list_container.xml')
part=layout.split('E: tw.nine.ReadingRail',1)[1].split('E: ',1)[0]
assert re.search(r'android:scrollbars.*\)0x0\b',part)
assert 'setVerticalScrollBarEnabled' in rail and 'setOverScrollMode' in rail
assert '->setPadding(IIII)' in rail and 'p2, 0xc' in rail and 'p2, 0x10' in rail
assert '貼上' in literals(local) and '->picker()V' in local
assert 'Paste;->tap()' in ''.join(t.read_text() for t in d.glob('Local*.smali'))
assert not list(d.glob('HanDisplay*.smali'))
excluded=set(int(h,16) for h in re.findall(r'0x[0-9a-f]+',Path('patch/ExcludedHan.java').read_text().split('OLD={')[1].split('};')[0]))
assert len(excluded)==775 and {0x22528,0x22536}<=excluded
with ZipFile(apk) as z:
 assert not any('nine-han' in name or 'HAN-FONT' in name for name in z.namelist())
 for path in ['assets/lexicon.tsv','assets/next16.tsv']:
  body=z.read(path).decode()
  assert not excluded.intersection(map(ord,body))
  if 'lexicon' in path:assert len(body.splitlines())==159499
assert 'ExcludedHan;->contains(' in (d/'ZhuyinEngine.smali').read_text()
assert 'Suggestions;->letter(' in symbols and 'Suggestions;->clear(' not in symbols
assert 'Suggestions;->letter(' in eng and 'Suggestions;->letter(' in panel
assert 'LatinTerms;->choices(' in sg and 'QuickAdd;->persist(' in sg
assert '->saveTerm(' in sg and '➕' in literals(sg)
assert '0xfe' in wb and '->matches(' in wb
assert '->index(' in (d/'DictionaryStore.smali').read_text()
assert not (d/'CheckTerms.smali').exists()
print('19 OK: 775 characters absent, 159499 lexicon rows, no extra font. Paste and phonetics retained. English, numbers, symbols, prefix lookup and explicit save wired.')
# v19: check the signed application's composing toolbar, not the idle toolbar.
strip=(d/'TermStrip.smali').read_text()
assert 'Ltw/nine/TermStrip;-><init>(' in sg and '->setHorizontallyScrolling(Z)V' in sg
assert not {'123','注音'}.intersection(literals(sg)) and '->languageLabel(' not in sg
assert {'EN','➕'} <= literals(sg)
assert '123' in literals(local) and '->languageLabel(' in local
assert '->measureText(' in strip and '->getPaint()' in strip and '->scrollTo(' in strip and '->width:I' in strip
assert '->setTextSize(IF)' in strip and '->offset(' in strip
learn=(d/'Learning.smali').read_text()
bucket=learn.split('.method bucket(',1)[1].split('.end method',1)[0]
assert 'Reading;->boundary(' in bucket and 'ZhuyinEngine;->digitOf(' in bucket
assert '->remember(' in local and '->bucket(' in learn and '->weight(' in learn
print('19 OK: measured term strip with horizontal scroll, add key, empty-state toolbar and key-based learning.')
