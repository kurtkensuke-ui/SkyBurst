"""Build with JDK 25. Minecraft 26.2 uses unobfuscated class names."""
import json, hashlib, os, subprocess, tempfile, zipfile
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor

os.chdir(Path(__file__).resolve().parent)
cache = Path('build/deps')
cache.mkdir(parents=True, exist_ok=True)

def fetch(line):
    sha, name, url = line.split()
    p = cache/name
    if not p.exists() or hashlib.sha256(p.read_bytes()).hexdigest() != sha:
        subprocess.run(['curl','--retry','3','-fsSL',url,'-o',p], check=True)
    if hashlib.sha256(p.read_bytes()).hexdigest() != sha:
        raise ValueError('Invalid checksum for '+name)
    return p

with ThreadPoolExecutor(6) as pool:
    deps = list(pool.map(fetch, Path('dependencies.lock').read_text().splitlines()))
with tempfile.TemporaryDirectory(dir='build') as tmp:
    root = Path(tmp)
    classes = root/'classes'
    with zipfile.ZipFile(cache/'api.jar') as api:
        api_version = json.loads(api.read('fabric.mod.json'))['version']
        for name in api.namelist():
            if name.startswith('META-INF/jars/') and name.endswith('.jar'):
                nested = root/Path(name).name
                nested.write_bytes(api.read(name))
                deps.append(nested)
    cp = os.pathsep.join(map(str,deps))
    def run(*args):
        subprocess.run(args,check=True)
    run('javac','--release','25','-encoding','UTF-8','-proc:none','-cp',cp,'-d',classes,*sorted(Path('src').rglob('*.java')))
    cp = str(classes)+os.pathsep+cp
    run('javac','--release','25','-proc:none','-cp',cp,'-d',root,'Test.java')
    meta = json.loads(Path('resources/fabric.mod.json').read_text())
    run('java','-ea','-cp',str(root)+os.pathsep+cp,'skyburst.Test',api_version,meta['depends']['fabric-api'])
    target = Path(f"build/SkyBurst-{meta['version']}+mc{meta['depends']['minecraft']}.jar")
    with zipfile.ZipFile(target,'w') as out:
        for directory in (classes,Path('resources')):
            for p in sorted(directory.rglob('*')):
                if p.is_file():
                    out.writestr(zipfile.ZipInfo(p.relative_to(directory).as_posix()),p.read_bytes())
    print(target,hashlib.sha256(target.read_bytes()).hexdigest())
