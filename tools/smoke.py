"""Optional Fabric Loader boot check, no game session, account or server."""
from pathlib import Path
import os,hashlib,json,subprocess,shutil,tempfile,urllib.request
os.chdir(Path(__file__).resolve().parents[1])
deps=Path(os.getenv('LFD_LIBS','.deps')).resolve()
def tool(cmd):
    return str(Path(os.environ['JAVA_HOME'])/'bin'/cmd) if os.getenv('JAVA_HOME') else cmd
def get(url,sha1):
    path=deps/'runtime'/url.split('/')[-1]
    if not path.exists():
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_bytes(urllib.request.urlopen(url,timeout=180).read())
    if hashlib.sha1(path.read_bytes()).hexdigest()!=sha1:raise ValueError(path.name)
    return path
mc=get('https://piston-meta.mojang.com/v1/packages/bf32ea63c2916b974ab4eaa7af9b7b5a333b6448/26.3.json','bf32ea63c2916b974ab4eaa7af9b7b5a333b6448')
libs=[x['downloads']['artifact'] for x in json.loads(mc.read_text())['libraries']
      if 'natives' not in x['name'] or x['name'].endswith('natives-linux')]
libs+=json.loads(Path('tools/loader.json').read_text())
loader=deps/'fabric-loader-0.20.1.jar'
cp=[loader,deps/'client.jar']+[get(x['url'],x['sha1']) for x in libs]
with tempfile.TemporaryDirectory() as tmp:
    mods=Path(tmp)/'mods'
    mods.mkdir()
    for jar in [deps/'fabric-api-0.170.0+26.3.jar',Path('build/LFDmg-0.1.0-alpha.4-mc26.3.jar')]:
        shutil.copy(jar,mods)
    subprocess.run([tool('javac'),'-cp',str(loader),'-d',tmp,'tests/FabricSmoke.java'],check=True)
    subprocess.run([tool('java'),'-cp',os.pathsep.join([tmp]+list(map(str,cp))),'FabricSmoke','--version','26.3','--gameDir','.'],cwd=tmp,check=True)
