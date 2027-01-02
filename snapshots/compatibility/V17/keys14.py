from pathlib import Path
p=Path("src/apktool.yml")
s=p.read_text()
assert 'versionCode: 1081613' in s and '38724-nine13' in s
p.write_text(s.replace('1081613','1081614').replace('38724-nine13','38724-nine14'))
