"""Optional regeneration. Extract Debian fonts-hanazono 20170904-3 to font17/hana first."""
from pathlib import Path
from fontTools import subset
from fontTools.ttLib import TTFont
import hashlib
root=Path('font17/hana/usr/share')
dest=Path('patch/assets')
codes={ord(c) for line in (dest/'lexicon.tsv').read_text().splitlines() for c in line.split('\t')[0]}
codes.update(map(ord,(dest/'next16.tsv').read_text()))
groups={'A':sorted(c for c in codes if 0x3400<=c<0x4e00 or 0x9fa6<=c<=0x9fff or 0xf900<=c<=0xfaff),
        'B':sorted(c for c in codes if c>0xffff)}
notes=['Nine Extended Han subsets for the keyboard. Derived from HanaMinA and HanaMinB (20170904), created by GlyphWiki, under Hanazono Font License. Subset and renamed.','https://deb.debian.org/debian/pool/main/f/fonts-hanazono/fonts-hanazono_20170904-3_all.deb']
for name,chars in groups.items():
 src=root/('fonts/truetype/hanazono/HanaMin'+name+'.ttf')
 out=dest/('nine-han-'+name+'.ttf')
 font=TTFont(src,recalcTimestamp=False)
 options=subset.Options()
 options.layout_features=[]
 options.hinting=False
 options.drop_tables+=['GSUB','GPOS','GDEF','BASE','vhea','vmtx','VORG']
 tool=subset.Subsetter(options=options)
 tool.populate(unicodes=chars)
 tool.subset(font)
 family='Nine Extended Han '+name
 for r in font['name'].names:
  value={1:family,2:'Regular',3:family+' Regular 1.0',4:family+' Regular',6:'NineExtendedHan'+name+'-Regular',16:family,17:'Regular'}.get(r.nameID)
  if value:r.string=value.encode(r.getEncoding())
 font.save(out)
 f=TTFont(out)
 assert set(f.getBestCmap())==set(chars)
 assert all(f['glyf'][f.getBestCmap()[c]].numberOfContours!=0 for c in chars)
 print(name,len(chars),out.stat().st_size)
 notes.append(src.name+' SHA-256 '+hashlib.sha256(src.read_bytes()).hexdigest())
notes.append((root/'doc/fonts-hanazono/copyright').read_text())
(dest/'HAN-FONT-NOTICE.txt').write_text('\n'.join(notes))
