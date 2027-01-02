from pathlib import Path
from shutil import copyfile
p=Path('src/apktool.yml')
s=p.read_text()
assert '1081616' in s and '38724-nine16' in s
p.write_text(s.replace('1081616','1081617').replace('38724-nine16','38724-nine17'))
p=Path('src/res/layout/chinese_ver_candidates_list_container.xml')
s=p.read_text()
assert 'tw.nine.ReadingRail' in s and s.count('android:scrollbars="vertical"')==1
p.write_text(s.replace('android:scrollbars="vertical" android:scrollbarStyle="insideOverlay"', 'android:scrollbars="none" android:overScrollMode="never"'))
for name in ['nine-han-A.ttf','nine-han-B.ttf','HAN-FONT-NOTICE.txt']:
 copyfile('patch/assets/'+name,'src/assets/'+name)
