"""Run after building both APKs. Optional argument: path to V19 for upgrade checks."""
import os, re, sys, hashlib, subprocess, zipfile
from pathlib import Path
tools=Path(os.environ.get("TOOLS","../android-15")).resolve()
def command(tool,*args):
    return subprocess.check_output([str(tools/tool),*args],text=True)
def certificate(apk):
    info=command("apksigner","verify","--print-certs",apk)
    return re.search(r"Signer #1 certificate SHA-256 digest: (\w+)",info).group(1)
old=None
if len(sys.argv)>1:
    old=sys.argv[1]
    prev=command("aapt2","dump","badging",old)
    assert "name='com.nuance.swype.oppo.nine'" in prev and "versionCode='1081619'" in prev
    print("V19",certificate(old))
common=None
for variant,package in [("standalone","tw.nine.modern"),("upgrade","com.nuance.swype.oppo.nine")]:
    apk=Path("Nine-Zhuyin-20-"+variant+".apk")
    cert=certificate(apk)
    props=command("aapt2","dump","badging",apk)
    assert "name='"+package+"'" in props and "versionCode='1081620'" in props
    assert "targetSdkVersion:'35'" in props and "minSdkVersion:'26'" in props
    assert "provides-component:'ime'" in props and "native-code:" not in props
    xml=command("aapt2","dump","xmltree","--file","AndroidManifest.xml",apk)
    assert 'android.permission.BIND_INPUT_METHOD' in xml and 'tw.nine.NineIME' in xml
    assert 'uses-permission' not in xml
    command("zipalign","-c","4",apk)
    with zipfile.ZipFile(apk) as z:
        assert z.testzip() is None
        assert not any(x.startswith("lib/") or x.endswith(".so") or z.open(x).read(4)==b'\x7fELF' for x in z.namelist())
        assert [x for x in z.namelist() if x.endswith('.dex')]==['classes.dex']
        dex=z.read('classes.dex')
        assert all(x not in dex for x in (b'libSwypeCore',b'libnmsp',b'Lcom/nuance/',b'loadLibrary'))
        assert b'Ltw/nine/NineIME;' in dex and b'is64Bit' in dex
        for f in Path('app/src/main/assets').iterdir():
            assert z.read('assets/'+f.name)==f.read_bytes()
        if common is not None:assert common==(cert,dex)
        common=cert,dex
    if old and variant=='upgrade':assert cert==certificate(old)
    print(apk.name,package,"no ELF / no .so / one DEX / IME / no uses-permission / API 26..target 35 / assets / signing / alignment OK")
    print("SHA256",hashlib.sha256(apk.read_bytes()).hexdigest(),"cert",cert)
