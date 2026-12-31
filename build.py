"""Reproducible Java 25 build against the named Mojang client. No redistribution of dependencies."""
from pathlib import Path
import subprocess,os,json,hashlib,urllib.request,zipfile,tempfile,sys
os.chdir(Path(__file__).resolve().parent)
deps=Path(os.getenv('LFD_LIBS','.deps'))
deps.mkdir(exist_ok=True)
cp=[]
def tool(name):
    return str(Path(os.environ['JAVA_HOME'])/'bin'/name) if os.getenv('JAVA_HOME') else name
def run(*args):
    subprocess.run(list(map(str,args)),check=True)
for url,digest in json.loads(Path('dependencies.json').read_text()).items():
    dest=deps/url.split('/')[-1]
    data=dest.read_bytes() if dest.exists() else urllib.request.urlopen(url,timeout=180).read()
    if hashlib.sha256(data).hexdigest()!=digest:raise SystemExit('Checksum mismatch '+str(dest))
    if not dest.exists():dest.write_bytes(data)
    cp.append(str(dest.resolve()))
    if dest.name.startswith('fabric-api-'):
        with zipfile.ZipFile(dest) as z:
            for entry in z.namelist():
                if entry.startswith('META-INF/jars/') and entry.endswith('.jar'):
                    module=deps/'modules'/Path(entry).name
                    module.parent.mkdir(exist_ok=True)
                    module.write_bytes(z.read(entry));cp.append(str(module.resolve()))
Path('build').mkdir(exist_ok=True)
with tempfile.TemporaryDirectory(dir='build') as tmp:
    classes=Path(tmp)/'classes'
    tests=Path(tmp)/'tests'
    run(tool('javac'),'--release','25','-encoding','UTF-8','-cp',os.pathsep.join(cp),'-d',classes,*sorted(Path('src').rglob('*.java')))
    jar=Path('build/LFDmg-0.1.0-alpha.4-mc26.3.jar')
    staging=Path(tmp)/jar.name
    run(tool('jar'),'--create','--file',staging,'--date=2026-12-31T00:00:00Z','-C',classes,'.','-C','resources','.')
    cp.insert(0,str(staging))
    run(tool('javac'),'--release','25','-encoding','UTF-8','-cp',os.pathsep.join(cp),'-d',tests,'tests/Regression.java')
    run(tool('java'),'-ea','-cp',os.pathsep.join([str(tests)]+cp),'Regression')
    run(sys.executable,'tests/check.py',staging)
    staging.replace(jar)
    print(jar,hashlib.sha256(jar.read_bytes()).hexdigest())
