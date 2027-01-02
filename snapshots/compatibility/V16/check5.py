from pathlib import Path
import re
base=Path('check05/smali/com/nuance/swype/input')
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
 assert fn in Path('check05/smali_classes2/tw/nine/Bar.smali').read_text()
print('Verified packaged DEX: contact observer path removed, close handler and manual dictionary APIs retained')
calls=set()
for file in Path('check05/smali').rglob('*.smali'):
 s=file.read_text()
 calls.update(re.findall(r'invoke-static \{[^}]*\}, Ltw/nine/(\w+);->(\S+)',s))
for name,sig in calls:
 text=Path('check05/smali_classes2/tw/nine/'+name+'.smali').read_text()
 assert text.startswith('.class public') and '.method public static '+sig+'\n' in text, (name,sig)
assert ('Local','finish()V') in calls
print(len(calls),'cross-dex static method signatures verified')
from zipfile import ZipFile
with ZipFile('Swype-Nine-test5.apk') as apk:
 assert apk.read('assets/lexicon.tsv')==Path('patch/assets/lexicon.tsv').read_bytes()
 assert apk.read('lib/armeabi/libSwypeCore.so')==Path('src/lib/armeabi/libSwypeCore.so').read_bytes()
