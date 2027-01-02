"""Disable external personal-data ingestion, retaining Swype's local UDB/DLM."""
from pathlib import Path
import re
root=Path('src')
d=root/'smali/com/nuance/swype/input'
def sub(p,pattern,replace):
 s=p.read_text()
 s,n=re.subn(pattern,replace,s,flags=re.M)
 assert n==1,(str(p),pattern,n)
 p.write_text(s)
def disable(file,signature,boolean=False):
 ret='    .locals 1\n    const/4 v0, 0x0\n    return v0' if boolean else '    .locals 0\n    return-void'
 sub(d/(file+'.smali'),r'^(\.method [^\n]* '+re.escape(signature)+r')\n[\s\S]*?^\.end method$',lambda m:m[1]+'\n'+ret+'\n.end method')
sub(root/'apktool.yml',r'^  versionCode: 1081603$','  versionCode: 1081604')
sub(root/'apktool.yml',r'^  versionName: 1.8.16.1081603.38724-nine3$','  versionName: 1.8.16.1081604.38724-nine4')
sub(d/'IME$8.smali',r'^    invoke-virtual \{v2\}, Lcom/nuance/swype/input/IMEApplication;->startScrapingServices\(\)V$', '    nop')
for sig in ['startScrapingServices()V','startScraperContacts()V','startScraperAndroidDictionary()V','startSmsCalllogScraperService(Lcom/nuance/sns/sms/SMSCalllogScraper$TARGET;)V']:
 disable('IMEApplication',sig)
disable('UserPreferences','getAutoImportContacts()Z',True)
disable('chinese/ChineseContactsSyncWrapper','create()V')
disable('udb/sync/SyncDataProviderManager','addProviderInternal(Landroid/content/Context;Lcom/nuance/swype/input/udb/sync/SyncDataProvider;)V')
sub(root/'AndroidManifest.xml',r'^ *<service android:name="com.nuance.sns.sms.SMSCalllogScraper" */>$','')
