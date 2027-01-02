from pathlib import Path
from shutil import copyfile
p=Path("src/apktool.yml")
s=p.read_text()
assert '1081617' in s and '38724-nine17' in s
p.write_text(s.replace('1081617','1081618').replace('38724-nine17','38724-nine18'))
for name in ['nine-han-A.ttf','nine-han-B.ttf','HAN-FONT-NOTICE.txt']:
 (Path('src/assets')/name).unlink(missing_ok=True)
copyfile('patch/assets/lexicon.tsv','src/assets/lexicon.tsv')
