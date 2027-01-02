"""Rebuild counts from the same attributed corpus and conversion used by model16."""
from pathlib import Path
from collections import Counter
import re,bz2,sys,hashlib
from opencc import OpenCC
source=Path(sys.argv[1])
if hashlib.sha256(source.read_bytes()).hexdigest()!='aa78ac9fe4686e3a2b366251d5d1d4a84caa0b05b3a8a96aa4d833893b6171ed': raise RuntimeError('Unexpected corpus')
cc=OpenCC('s2twp')
counts=Counter()
with bz2.open(source,'rt',encoding='utf8') as f:
 for line in f:
  i,lang,s,author,*_=line.split('\t')
  if not author or author==r'\N':continue
  for part in re.findall('[一-鿿]{2,}',cc.convert(s)):
   k=len(part)
   for n in range(2,min(k,7)+1):
    counts.update(part[j:j+n] for j in range(k-n+1))
for n in range(2,8):
 print(n,[(floor,sum(1 for k,c in counts.items() if c>=floor and len(k)==n)) for floor in (2,3,4,6,10)])
with open('build/ngrams.tsv','w',encoding='utf8') as out:
 for k,c in sorted(counts.items()):
  if c>=2:out.write(k+'\t'+str(c)+'\n')
