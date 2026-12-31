import csv,json
from pathlib import Path as P
rows=list(csv.DictReader(open('data/coverage.csv')))
index={r['id']:r for r in rows}
states=['조사 대기','조사 중','공식 확인 완료','인게임 검증 필요','구현 완료','테스트 완료','미지원','DPS와 무관함']
db={}
for r in csv.DictReader(open('data/mechanics.tsv'),delimiter='\t'):
    rec=index[r['id']]
    if r['source']=='NEU':
        key=r['id']
        if key.startswith('enchant:'):key='item:'+key[8:].upper()+';5'
        r['source']=index[key]['source']
    rec['status']=r['status']
    db[r['id']]=dict(**r,checked='2026-12-31',version='Live 0.28 reference',inGameVerified=False)
assert all(r['status'] in states for r in rows)
P('data/knowledge.json').write_text(json.dumps(db,ensure_ascii=False,indent=2))
P('data/pending.txt').write_text(''.join(k+'\n' for k,v in db.items() if not v['inGameVerified']))

# Keep extracted text separate from hand-reviewed formulas. Preserve mixed-case NEU keys.
neu=json.loads(P('data/neu.json').read_text())
en=neu['enchants']
levels={}
for item,(name,lines) in neu['items'].items():
    key,sep,lvl=item.rpartition(';')
    if not sep or not lvl.isdigit() or 'Combinable in Anvil' not in lines:continue
    levels.setdefault(key.lower(),{})[lvl]={'item':item,'lore':lines,'source':index['item:'+item]['source']}
library={}
for rec in rows:
    if not rec['id'].startswith('enchant:'):continue
    name=rec['id'][8:]
    key=name.lower()
    if key=='ultimate_duplex':key='ultimate_reiterate'
    candidate=levels.get(key,{})
    library[name]={'source':rec['source'],'items':candidate,'types':[k for k,v in en['enchants'].items() if name in v],
        'possibleConflicts':sorted({x for group in en['enchant_pools'] if key in [s.lower() for s in group] for x in group if x.lower()!=key}),
        'order':None,'verified':False,'revision':neu['revision']}
    if candidate and rec['status']=='조사 대기':rec['status']='조사 중'
P('data/enchants.json').write_text(json.dumps(library,ensure_ascii=False,indent=1))
with open('data/coverage.csv','w') as f:
    w=csv.DictWriter(f,rows[0].keys(),lineterminator='\n');w.writeheader();w.writerows(rows)
print('Indexed enchant keys with lore:',sum(bool(v['items']) for v in library.values()))
