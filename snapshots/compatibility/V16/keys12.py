from pathlib import Path
p=Path("src/apktool.yml")
s=p.read_text()
assert 'versionCode: 1081611' in s and '38724-nine11' in s
p.write_text(s.replace('1081611','1081612').replace('38724-nine11','38724-nine12'))
