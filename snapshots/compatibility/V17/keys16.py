from pathlib import Path
from shutil import copyfile
p=Path('src/apktool.yml')
s=p.read_text()
assert '1081615' in s and '38724-nine15' in s
p.write_text(s.replace('1081615','1081616').replace('38724-nine15','38724-nine16'))
for name in ['english16.tsv','next16.tsv','prediction-notices.txt','Tatoeba-credits.txt']:
 copyfile('patch/assets/'+name,'src/assets/'+name)
