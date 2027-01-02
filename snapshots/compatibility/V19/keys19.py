from pathlib import Path
p=Path("src/apktool.yml")
s=p.read_text()
assert '1081618' in s and '38724-nine18' in s
p.write_text(s.replace('1081618','1081619').replace('38724-nine18','38724-nine19'))
