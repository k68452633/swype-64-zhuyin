from pathlib import Path
import re
base=Path('check07/smali/com/nuance/swype/input')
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
 assert fn in Path('check07/smali_classes2/tw/nine/Bar.smali').read_text()
print('Verified packaged DEX: contact observer path removed, close handler and manual dictionary APIs retained')
calls=set()
for file in Path('check07/smali').rglob('*.smali'):
 s=file.read_text()
 calls.update(re.findall(r'invoke-static \{[^}]*\}, Ltw/nine/(\w+);->(\S+)',s))
for name,sig in calls:
 text=Path('check07/smali_classes2/tw/nine/'+name+'.smali').read_text()
 assert text.startswith('.class public') and '.method public static '+sig+'\n' in text, (name,sig)
assert ('Local','finish()V') in calls
print(len(calls),'cross-dex static method signatures verified')
from zipfile import ZipFile
with ZipFile('Swype-Nine-test7.apk') as apk:
 assert apk.read('assets/lexicon.tsv')==Path('patch/assets/lexicon.tsv').read_bytes()
 assert apk.read('lib/armeabi/libSwypeCore.so')==Path('src/lib/armeabi/libSwypeCore.so').read_bytes()

# Check the actual shipped bytecode after disassembly, both dex files.
for folder in Path('check07').glob('smali*'):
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
 assert codes==[63,49,50,51,8,63,52,53,54,6998,63,55,56,57,0xaa37,0xfed,0xb7b,48,32,10]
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
apk='Swype-Nine-test7.apk'
xml=tool('aapt','dump','xmltree',apk,'res/layout/chinese_ver_candidates_list_container.xml')
assert xml.index('E: tw.nine.ReadingRail')<xml.index('E: com.nuance.swype.input.chinese.VerCandidatesListView')
d=Path('check07/smali_classes2/tw/nine')
rail=(d/'ReadingRail.smali').read_text()
assert '.method public constructor <init>(Landroid/content/Context;Landroid/util/AttributeSet;)V' in rail
assert '->chooseReading(Ljava/lang/String;)V' in rail and '->setTone(C)V' in rail
local=(d/'Local.smali').read_text()
assert '->refreshRails()V' in local and '->readings(' in local
assert "versionCode='1081607'" in tool('aapt','dump','badging',apk)
tool('zipalign','-c','4',apk)
print('ReadingRail packaged and connected to the reading filter, tones and original punctuation list')
