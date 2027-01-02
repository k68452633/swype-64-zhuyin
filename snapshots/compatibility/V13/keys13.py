from pathlib import Path
p=Path("src/apktool.yml")
s=p.read_text()
assert 'versionCode: 1081612' in s and '38724-nine12' in s
p.write_text(s.replace('1081612','1081613').replace('38724-nine12','38724-nine13'))
