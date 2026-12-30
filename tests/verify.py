"""Run after building standalone APK. Optional argument: path to V29.2 for upgrade checks."""
import os, re, sys, hashlib, subprocess, zipfile
from pathlib import Path
tools=Path(os.environ.get("TOOLS","../android-15")).resolve()
def command(tool,*args):
    exe=tools/tool
    if os.name=="nt":
        exe=next((tools/(tool+ext) for ext in (".exe",".bat") if (tools/(tool+ext)).exists()),exe)
    return subprocess.check_output([str(exe),*args],text=True,encoding="utf-8")
def certificate(apk):
    info=command("apksigner","verify","--print-certs",apk)
    return re.search(r"Signer #1 certificate SHA-256 digest: (\w+)",info).group(1)
old=None
if len(sys.argv)>1:
    old=sys.argv[1]
    prev=command("aapt2","dump","badging",old)
    assert "name='tw.nine.modern'" in prev and "versionCode='1081633'" in prev
    print("V29.2",certificate(old))
common=None
for variant,package in [("standalone","tw.nine.modern")]:
    apk=Path("Swype-64-V29.3.apk")
    cert=certificate(apk)
    props=command("aapt2","dump","badging",apk)
    assert "name='"+package+"'" in props and "versionCode='1081634'" in props
    assert "versionName='2.9.3'" in props
    assert "targetSdkVersion:'35'" in props and "minSdkVersion:'26'" in props
    assert "provides-component:'ime'" in props and "native-code:" not in props
    xml=command("aapt2","dump","xmltree","--file","AndroidManifest.xml",apk)
    assert 'android.permission.BIND_INPUT_METHOD' in xml and 'tw.nine.NineIME' in xml
    assert xml.count("E: uses-permission ")==1 and "android.permission.VIBRATE" in xml
    command("zipalign","-c","4",apk)
    with zipfile.ZipFile(apk) as z:
        assert z.testzip() is None
        assert "application-label:'Swype 64位元版'" in props
        assert "label='Swype 64位元版'" in props
        for density in ['ldpi','mdpi','hdpi','xhdpi','xxhdpi']:
            icon=f'res/drawable-{density}-v4/swype_logo.png'
            assert icon in props
            assert z.read(icon)==Path(f'app/src/main/res/drawable-{density}/swype_logo.png').read_bytes()
            if len(sys.argv)>2:
                with zipfile.ZipFile(sys.argv[2]) as original:
                    assert z.read(icon)==original.read(icon)
        print("Launcher + labels and all 5 icon densities OK")
        assert not any(x.startswith("lib/") or x.endswith(".so") or z.open(x).read(4)==b'\x7fELF' for x in z.namelist())
        assert [x for x in z.namelist() if x.endswith('.dex')]==['classes.dex']
        dex=z.read('classes.dex')
        assert all(x not in dex for x in (b'libSwypeCore',b'libnmsp',b'Lcom/nuance/',b'loadLibrary'))
        assert b'Ltw/nine/NineIME;' in dex and b'is64Bit' in dex
        for f in Path('app/src/main/assets').iterdir():
            assert z.read('assets/'+f.name)==f.read_bytes()
        if common is not None:assert common==(cert,dex)
        common=cert,dex
    if old:
        baseline=Path(old)
        assert cert==certificate(baseline)
        assert "name='"+package+"'" in command("aapt2","dump","badging",baseline)
        with zipfile.ZipFile(baseline) as prevzip:
            for asset in Path("app/src/main/assets").iterdir():
                assert asset.read_bytes()==prevzip.read("assets/"+asset.name)
    print(apk.name,package,"no ELF / no .so / one DEX / IME / VIBRATE only / API 26..target 35 / assets / signing / alignment OK")
    print("SHA256",hashlib.sha256(apk.read_bytes()).hexdigest(),"cert",cert)
