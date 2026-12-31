from pathlib import Path
import sys,json,csv,zipfile
from api_mock import check_api

check_api()
if len(sys.argv) > 1:
    with zipfile.ZipFile(sys.argv[1]) as jar:
        assert not any(name.startswith(("backend/", "tools/")) for name in jar.namelist())
        for name in jar.namelist():
            assert b"HYPIXEL_API_KEY" not in jar.read(name)
            assert b"api.hypixel.net" not in jar.read(name)
rows=list(csv.DictReader(open('data/coverage.csv',encoding='utf8')))
ids={r['id'] for r in rows}
assert len(rows)==len(ids) and len(rows)>=10220
assert {'item:TERMINATOR','stat:attackSpeed','environment:kuudraHits','environment:scaling'}<=ids
kb=json.load(open('data/knowledge.json',encoding='utf8'))
assert set(kb)<=ids and set(kb)==set(Path('data/pending.txt').read_text().splitlines())
assert json.load(open('resources/fabric.mod.json'))['depends']['minecraft']=='=26.3'
print('Offline cache, rate limits, matrix and version checks passed')
