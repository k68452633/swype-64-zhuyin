"""Pack counts from count.py. Only statistics of supported Han characters are exported."""
from pathlib import Path
from math import log2
from struct import pack
import sys
assets=Path('app/src/main/assets')
allowed=set()
for line in open(assets/'lexicon.tsv',encoding='utf8'):
 allowed.update(line.partition('\t')[0])
weights={}
for line in open('build/ngrams.tsv',encoding='utf8'):
 text,n=line.strip().split('\t')
 if len(text)>6 or int(n)<(4 if len(text)==2 else 2 if len(text)==4 else 3) or not allowed.issuperset(text):continue
 weights[text]=int(n)
# Give ordinary Taiwanese word pairs some support even when sparse in translations.
for line in open('data/model16/daily.txt',encoding='utf8'):
 words=line.split()
 for i,v in enumerate(words[1:]):
  text=words[0]+v
  if 2<=len(text)<=6 and allowed.issuperset(text):
   weights[text]=max(weights.get(text,0),max(5,20-i*2))
def code(s):
 h=0
 for c in reversed(s):h=(h*65599+ord(c))&0xffffffffffffffff
 return h
entries={}
for phrase,n in weights.items():
 h=code(phrase)
 assert h and h not in entries
 m=len(phrase)
 entries[h]=round(min(175,12*log2(n+1)) if m==2 else min(480,144+45*(m-3)+32*log2(n+1)))
with (assets/'phrases23.bin').open('wb') as f:
 f.write(pack('>II',0x4e323350,len(entries)))
 for h,w in sorted(entries.items()):f.write(pack('>QH',h,w))
print('Packed',len(entries),'stats for lengths 2 through 6')
