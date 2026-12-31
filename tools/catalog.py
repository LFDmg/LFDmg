"""Offline NEU index. Never call Hypixel. Preserve prior reviews and retired records."""
import csv,json,pathlib,re,sys,hashlib
P=pathlib.Path
root=P(sys.argv[1])
commit=sys.argv[2]
url='https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO/blob/'+commit+'/'
def const(name):return json.loads((root/'constants'/f'{name}.json').read_text())
matrix=P('data/coverage.csv')
fields='id status source digest'.split()
old={r['id']:r for r in csv.DictReader(matrix.open())} if matrix.exists() else {}
out={}
def add(kind,key,path,payload):
    ident=kind+':'+key
    digest=hashlib.sha256(json.dumps(payload,sort_keys=True).encode()).hexdigest()[:20]
    prior=old.get(ident,{})
    state=prior.get('status','조사 대기') if prior.get('digest')==digest else '조사 대기'
    out[ident]=dict(zip(fields,[ident,state,url+path,digest]))
def clean(t):return re.sub('§.','',t)
lore={}
for f in sorted((root/'items').glob('*.json')):
    d=json.loads(f.read_text())
    lines=[clean(t) for t in d.get('lore',[])]
    add('item',f.stem,'items/'+f.name,d)
    if lines:lore[f.stem]=[clean(d.get('displayname','')),lines]
for kind,f,data in [('pet','petnums',const('petnums')),('reforge','reforges',const('reforges')),('shard','attribute_shards',{i['internalName']:i for i in const('attribute_shards')['attributes']}),
                    ('petItem','pets',const('pets')['pet_item_display_name_to_id'])]:
    for k,v in data.items():add(kind,k,'constants/'+f+'.json',v)
e=const('enchants')
for k in set(sum(e['enchants'].values(),[])):
    add('enchant',k,'constants/enchants.json',[[x for x,y in e['enchants'].items() if k in y],[p for p in e['enchant_pools'] if k in p]])
for line in P('data/scope.txt').read_text().splitlines():
    kind,*keys=line.split()
    for k in keys:add(kind,k,'',k)
for k,v in old.items():
    if k not in out:out[k]={**v,'status':'조사 대기','digest':'retired'}
with matrix.open('w') as w:
    c=csv.DictWriter(w,fields,lineterminator='\n');c.writeheader();c.writerows(out[k] for k in sorted(out))
P('data/neu.json').write_text(json.dumps(dict(revision=commit,items=lore,reforges=const('reforges'),pets=const('petnums'),enchants=e,shards=const('attribute_shards')),ensure_ascii=False,indent=1))
P('data/NEU-LICENSE').write_bytes((root/'LICENSE').read_bytes())
