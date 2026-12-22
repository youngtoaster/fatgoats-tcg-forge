"""Check data files, textures, and the actual reobfuscated distribution."""
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
import json
import sys
import struct

root = Path('src/main/resources')
assets = root / 'assets/fatgoats'
data = root / 'data/fatgoats'
expected = {}
for line in Path('tools/card-art.sha256').read_text().splitlines():
    digest, path = line.split()
    expected[path] = digest
assert len(expected) == 53
for path, digest in expected.items():
    assert sha256((root / path).read_bytes()).hexdigest() == digest, path
for resource in root.rglob('*.json'):
    doc = json.loads(resource.read_text())
    for tex in doc.get('textures', {}).values():
        if tex.startswith('fatgoats:'):
            assert (assets / 'textures' / (tex[9:]+'.png')).is_file(), tex
    for element in doc.get('elements', []):
        assert all(a < b for a,b in zip(element['from'],element['to'])), resource
        for face in element['faces'].values():
            ref = face['texture']
            assert not ref.startswith('#') or ref[1:] in doc['textures'], resource
for block in (assets / 'blockstates').glob('*.json'):
    assert (data / 'loot_tables/blocks' / block.name).is_file(), block
    assert (assets / 'models/block' / block.name).is_file(), block
    assert (assets / 'models/item' / block.name).is_file(), block
for image in (assets/'textures').rglob('*.png'):
    raw = image.read_bytes()
    assert raw[:8] == b'\x89PNG\r\n\x1a\n', image
    w,h = struct.unpack('>II',raw[16:24])
    if image.parent.name == 'item':
        assert w == h == 32, image
    if image.parent.name == 'block' and w != h:
        assert h % w == 0 and json.loads(Path(str(image)+'.mcmeta').read_text())['animation'], image
sounds = json.loads((assets/'sounds.json').read_text())
for name in ('score', 'stands', 'cheer'):
    for entry in sounds['arena.'+name]['sounds']:
        key = entry if isinstance(entry,str) else entry['name']
        sound = assets/'sounds'/(key.removeprefix('fatgoats:')+'.ogg')
        assert sound.read_bytes().startswith(b'OggS'), sound
staff = json.loads((assets/'models/item/relic_staff.json').read_text())
assert staff['textures']['layer0'] == 'fatgoats:item/relic_staff'
for hand in ['lefthand','righthand']:
    assert staff['display']['thirdperson_'+hand]['scale'] == [0,0,0]
if len(sys.argv)>1:
    with ZipFile(sys.argv[1]) as jar:
        assert jar.testzip() is None
        assert 'com/fatgoats/tcg/client/screen/BroadcastScreen.class' in jar.namelist()
        assert "com/fatgoats/tcg/client/render/summon/Summons.class" in jar.namelist()
        assert "com/fatgoats/tcg/data/SummonSequence.class" in jar.namelist()
        for index in range(3):
            path=f"assets/fatgoats/textures/flight/lands_{index}.png"
            image=jar.read(path)
            w,h=struct.unpack(">II",image[16:24])
            assert w==h and w>=1024, path
        for component in ("quest/CompanionManager", "client/render/CompanionRenderer", "client/render/summon/Rift"):
            assert "com/fatgoats/tcg/"+component+".class" in jar.namelist()
        assert "com/fatgoats/tcg/quest/CompanionTest.class" not in jar.namelist()
        assert "com/fatgoats/tcg/quest/PlaySequenceTest.class" not in jar.namelist()
        assert "com/fatgoats/tcg/client/render/SolidVisionMesh.class" not in jar.namelist()
        assert 'com/fatgoats/tcg/TableAndSleeveTests.class' not in jar.namelist()
        assert b'm_90584_(DDD)V' in jar.read('META-INF/accesstransformer.cfg')
        assert not any('astral_goat' in path or 'AstralGoat' in path for path in jar.namelist())
        assert 'com/fatgoats/tcg/client/render/SleeveAnimator.class' in jar.namelist()
        for path in root.rglob('*'):
            if path.is_file() and path.suffix not in ['.toml','.mcmeta']:
                assert jar.read(path.relative_to(root).as_posix()) == path.read_bytes(), path
        assert b'${mod_version}' not in jar.read('META-INF/mods.toml')
        assert jar.read('com/fatgoats/tcg/FatGoatsMod.class')[6:8] == bytes([0,61])
        assert 'com/fatgoats/tcg/network/C2SDuelFinishPacket.class' not in jar.namelist()
print('Verified original card artwork, item sprites, block models and drops.')
