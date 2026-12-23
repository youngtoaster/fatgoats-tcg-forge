"""Build the 18.4 model-only release on the published, checksum-pinned 18.3.0 game.

The Git tag lacks 18.3.0 gameplay sources and resources. Only the standalone
summon package is being updated. Preserve all other shipped classes and data.
"""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile, ZIP_DEFLATED
from urllib.request import urlopen
import shutil
import sys

DIGEST = 'f0cf43155f06b7113e152d4b8c7c0643b5bd5b3318b23bcc36a5fca29eefbb7e'
BASE = Path('build/figure-base/fatgoats-1.20.1-18.3.0.jar')
URL = 'https://github.com/youngtoaster/fatgoats-tcg-forge/releases/download/18.3.0/' + BASE.name
MODELS = 'com/fatgoats/tcg/client/render/summon/'
META = {'META-INF/mods.toml', 'META-INF/MANIFEST.MF'}


def base_path():
    if not BASE.exists():
        BASE.parent.mkdir(exist_ok=True, parents=True)
        tmp = BASE.with_suffix('.download')
        with urlopen(URL, timeout=90) as src, tmp.open('wb') as dst:
            shutil.copyfileobj(src, dst)
        if sha256(tmp.read_bytes()).hexdigest() != DIGEST:
            raise ValueError('Incorrect 18.3.0 download')
        tmp.replace(BASE)
    if sha256(BASE.read_bytes()).hexdigest() != DIGEST:
        raise ValueError('18.3.0 release checksum mismatch')
    return BASE


def model(name):
    return name.startswith(MODELS) and name.endswith('.class') and not name.startswith(MODELS+'Rift')


def files(jar):
    return {n for n in jar.namelist() if not n.endswith('/')}


def verify(path):
    with ZipFile(base_path()) as baseline, ZipFile(path) as result:
        before, after = files(baseline), files(result)
        unchanged = {n for n in before if not model(n)}
        if unchanged != {n for n in after if not model(n)}:
            raise ValueError('Non-model entries added or lost')
        for n in unchanged - META:
            if result.read(n) != baseline.read(n):
                raise ValueError('Unrelated 18.3.0 content changed: ' + n)
        for n in ('Summons', 'Legends', 'Sculpt', 'Sculpt$Sink', 'Cast', 'Portrait', 'Figures'):
            if result.read(MODELS+n+'.class')[6:8] != bytes([0, 61]):
                raise ValueError('Expected Java 17 model: ' + n)
        if b'jacob_the_celebrant' not in result.read(MODELS+'Cast.class'):
            raise ValueError('Missing 18.3.0 Celebrant ID')
        print('Verified 18.3.0 release SHA-256 and', len(unchanged - META), 'unchanged game entries')


def assemble(path):
    version = path.stem.removeprefix('fatgoats-1.20.1-')
    tmp = path.with_suffix('.staged')
    with ZipFile(base_path()) as baseline, ZipFile(path) as built, ZipFile(tmp, 'w', ZIP_DEFLATED) as out:
        for n in baseline.namelist():
            if model(n) or n.endswith('/'):
                continue
            data = baseline.read(n)
            if n in META:
                data = data.replace(b'18.3.0', version.encode())
            out.writestr(n, data)
        for n in sorted(filter(model, files(built))):
            out.writestr(n, built.read(n))
    verify(tmp)
    tmp.replace(path)


if __name__ == '__main__':
    assemble(Path(sys.argv[1]))
