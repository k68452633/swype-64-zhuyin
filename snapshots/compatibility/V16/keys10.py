from pathlib import Path
p=Path("src/apktool.yml")
s=p.read_text()
assert 'versionCode: 1081609' in s
p.write_text(s.replace("1081609","1081610").replace("nine9","nine10"))
