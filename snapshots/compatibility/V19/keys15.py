from pathlib import Path
import re
root=Path('src')
p=root/'apktool.yml'
s=p.read_text()
assert 'versionCode: 1081614' in s and '38724-nine14' in s
p.write_text(s.replace('1081614','1081615').replace('38724-nine14','38724-nine15'))
p=root/'res/values/arrays.xml'
s=p.read_text()
m=re.search(r'<string-array name="chinese_symbol">.*?</string-array>',s,re.S)
items=re.findall(r'<item>(.*?)</item>',m[0])
assert len(items)==28 and items[7]=='¥' and ''.join(items[8:20])=='「」『』‘’“”（）［］【】〖〗〔〕〘〙〈〉《》'
new=items[:7]+list(''.join(items[8:20]))+items[20:]
assert len(new)==39
p.write_text(s[:m.start()]+'<string-array name="chinese_symbol">\n'+''.join('        <item>'+item+'</item>\n' for item in new)+'    </string-array>'+s[m.end():])
# Skip only the secondary artwork, including labels assigned dynamically at runtime.
p=root/'smali/com/nuance/swype/input/KeyboardViewEx.smali'
s=p.read_text()
i=s.index('.method protected drawKey(')
j=s.index('    .line 1858',i)
assert 'if-eqz v5, :cond_4' in s[j-90:j] and 'move-object/from16 v1, p3' in s[j-270:j]
p.write_text(s[:j]+"""    iget-object v0, v1, Lcom/nuance/swype/input/KeyboardEx$Key;->codes:[I
    if-eqz v0, :nine_alt_ok
    array-length v5, v0
    if-eqz v5, :nine_alt_ok
    const/4 v5, 0x0
    aget v0, v0, v5
    const/16 v5, 0x20
    if-eq v0, v5, :cond_4
    const/16 v5, 0xfed
    if-eq v0, v5, :cond_4
    :nine_alt_ok
"""+s[j:])
