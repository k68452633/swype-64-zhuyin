from pathlib import Path
import re
base=Path('check04/smali/com/nuance/swype/input')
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
 assert fn in Path('check04/smali_classes2/tw/nine/Bar.smali').read_text()
print('Verified packaged DEX: contact observer path removed, close handler and manual dictionary APIs retained')
