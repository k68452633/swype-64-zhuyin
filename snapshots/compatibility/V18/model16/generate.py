# Execute from workspace root with the referenced source files under data16/.
from collections import defaultdict,Counter
from pathlib import Path
import bz2,re,html
from opencc import OpenCC
base=Path('data16')
assets=Path('patch/assets')
lex={}
for line in (assets/'lexicon.tsv').read_text().splitlines():
 w,f,reading=line.split('\t')
 lex[w]=max(int(f),lex.get(w,0))
cc=OpenCC('s2twp')
hist=defaultdict(Counter)
ids=defaultdict(list)
with bz2.open(base/'full.bz2','rt',encoding='utf8') as f:
 for line in f:
  i,lang,s,author,*_=line.split('\t')
  if not author or author==r'\N':continue
  ids[author].append(i)
  s=cc.convert(s)
  for part in re.findall('[一-鿿]{2,}',s):
   for j in range(1,len(part)):
    v=part[j]
    for size in (4,3,2):
     if len(part)-j>=size and lex.get(part[j:j+size],0)>=375:
      v=part[j:j+size];break
    if v in ('湯姆','瑪麗','約翰','湯','姆','死','殺','性','媽的','幹','操','屎','笨蛋','白痴','自殺','殺死','日本','法語','法國','法文','波士頓','英語','湯瑪斯'):continue
    for n in range(1,min(j,4)+1):
     h=part[j-n:j]
     if n==1 or h in lex or n==2:
      hist[h][v]+=1
print('counted',len(hist),flush=True)
# Exact context is ranked ahead of suffixes. Include frequent phrase continuations.
result=defaultdict(dict)
def add(h,v):
 if v and v not in result[h]:result[h][v]=None
for line in Path('patch/model16/daily.txt').read_text().splitlines():
 if line.strip():
  h,*vs=line.split()
  for v in vs:add(h,v)
for h,c in hist.items():
 for word,k in c.most_common(12):
  if k>=3:add(h,word)
for w in sorted(lex,key=lex.get,reverse=True):
 if lex[w]<470 or not 2<=len(w)<=5:continue
 for n in range(1,len(w)):
  if n>1 and w[:n] not in lex:continue
  if len(result[w[:n]])<16:add(w[:n],w[n:])
with (assets/'next16.tsv').open('w') as f:
 for h,vs in sorted(result.items()):
  if vs:f.write('\t'.join([h]+list(vs)[:16])+'\n')
print('contexts',len(result),'items',sum(min(16,len(l)) for l in result.values()))
with (assets/'Tatoeba-credits.txt').open('w') as f:
 f.write('Tatoeba Mandarin sentence contributors, https://tatoeba.org/ (CC BY 2.0 FR)\nhttps://creativecommons.org/licenses/by/2.0/fr/\nAdaptation: conversion to Traditional Chinese and aggregated context counts. No sentences included.\nSource sentence URLs: https://tatoeba.org/en/sentences/show/ followed by the ID below.\n')
 for a,l in sorted(ids.items()):f.write(a+'\t'+' '.join(l)+'\n')
raw=base/'frequency_dictionary_en_82_765.txt'
counts={}
for row in raw.read_text(encoding='utf-8-sig').splitlines():
 w,num=row.split()
 if re.fullmatch("[a-z]{1,24}",w) and (len(w)>1 or w in ['a','i']):counts[w]=max(counts.get(w,0),int(num))
for w in ['android','youtube','wifi','iphone','taiwan','taipei','swype','chatgpt','instagram','github','google','facebook','microsoft','gmail','openai','bluetooth']:
 counts[w]=max(counts.get(w,0),2000000)
for w in ['teh','adn','saterday','satarday','helllo','wrold','helo','recieve','taht','tommorow','thier','hwo','hte','wierd','becuase','adress']:
 counts.pop(w,None)
ranks={w:i for i,w in enumerate(sorted(counts,key=counts.get,reverse=True))}
with (assets/'english16.tsv').open('w') as f:
 for w in sorted(counts):f.write(w+'\t'+str(ranks[w])+'\n')
notices="""English dictionary adapted from SymSpell by Wolf Garbe
https://github.com/wolfgarbe/SymSpell/blob/master/SymSpell/frequency_dictionary_en_82_765.txt
Edited, filtered, converted to relative rank and sorted for Nine. Java implementation is independent.
Underlying sources credited by the SymSpell project:
Google Books Ngram data, https://books.google.com/ngrams/ (CC BY 3.0, https://creativecommons.org/licenses/by/3.0/)
SCOWL, https://wordlist.aspell.net/scowl_v1-readme/
Chinese prediction counts use Tatoeba; see Tatoeba-credits.txt. Phrase continuations use Chewing, see DICTIONARY-NOTICE.txt.
"""
scowl=html.unescape((base/'scowl1.html').read_text().split('COPYRIGHT, SOURCES, and CREDITS:')[1].split('</pre>')[0])
(assets/'prediction-notices.txt').write_text(notices+(base/'LICENSE').read_text()+'\nSCOWL copyright, sources and credits\n'+scowl)
print('English',len(counts))
