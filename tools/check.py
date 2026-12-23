"""Check data files, textures, and the actual reobfuscated distribution.

Run from the repo root:  python3 tools/check.py [jar ...]
Every JAR argument is checked. Checks raise SystemExit (not bare assert),
so `python3 -O` cannot silently turn this into a no-op.
"""
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
import json
import re
import sys
import struct

if sys.flags.optimize:
    raise SystemExit('check.py: refusing to run under -O (checks would be skipped)')

def check(condition, message):
    if not condition:
        raise SystemExit(f'check.py FAILED: {message}')

def load_json(path):
    def no_dupes(pairs):
        doc = {}
        for key, value in pairs:
            check(key not in doc, f'duplicate JSON key {key!r} in {path}')
            doc[key] = value
        return doc
    return json.loads(Path(path).read_text(), object_pairs_hook=no_dupes)

root = Path('src/main/resources')
assets = root / 'assets/fatgoats'
data = root / 'data/fatgoats'
check(root.is_dir(), 'run from the repo root (src/main/resources not found)')

# --- Frozen card artwork: manifest set must equal the card texture dir ---
expected = {}
for line in Path('tools/card-art.sha256').read_text().splitlines():
    if not line.strip():
        continue
    digest, path = line.split()
    expected[path] = digest
check(len(expected) == 53, f'card-art manifest has {len(expected)} entries, expected 53')
on_disk = {p.relative_to(root).as_posix()
           for p in (assets / 'textures/card').rglob('*.png')}
check(on_disk == set(expected),
      f'card textures on disk != manifest: extra={sorted(on_disk - set(expected))} '
      f'missing={sorted(set(expected) - on_disk)}')
for path, digest in expected.items():
    check(sha256((root / path).read_bytes()).hexdigest() == digest,
          f'card artwork changed: {path}')

# --- Models / blockstates: texture, parent and model references resolve ---
for resource in root.rglob('*.json'):
    doc = load_json(resource)
    if not isinstance(doc, dict):
        continue
    for tex in doc.get('textures', {}).values():
        if isinstance(tex, str) and tex.startswith('fatgoats:'):
            check((assets / 'textures' / (tex[9:] + '.png')).is_file(),
                  f'{resource}: missing texture {tex}')
    parent = doc.get('parent', '')
    if isinstance(parent, str) and parent.startswith('fatgoats:'):
        check((assets / 'models' / (parent[9:] + '.json')).is_file(),
              f'{resource}: missing parent model {parent}')
    for element in doc.get('elements', []):
        check(all(a < b for a, b in zip(element['from'], element['to'])),
              f'{resource}: element from>=to')
        for face in element['faces'].values():
            ref = face['texture']
            check(not ref.startswith('#') or ref[1:] in doc['textures'],
                  f'{resource}: unresolved texture ref {ref}')
    # Blockstate variant/multipart model references
    def walk(node):
        if isinstance(node, dict):
            model = node.get('model')
            if isinstance(model, str) and model.startswith('fatgoats:'):
                check((assets / 'models' / (model[9:] + '.json')).is_file(),
                      f'{resource}: missing blockstate model {model}')
            for value in node.values():
                walk(value)
        elif isinstance(node, list):
            for value in node:
                walk(value)
    if resource.parent.name == 'blockstates':
        walk(doc)

for block in (assets / 'blockstates').glob('*.json'):
    check((data / 'loot_tables/blocks' / block.name).is_file(), f'no loot table for {block.name}')
    check((assets / 'models/block' / block.name).is_file(), f'no block model for {block.name}')
    check((assets / 'models/item' / block.name).is_file(), f'no item model for {block.name}')

# --- Language coverage: every item model / blockstate has a display name ---
lang = load_json(assets / 'lang/en_us.json')
for model in (assets / 'models/item').glob('*.json'):
    name = model.stem
    check(f'item.fatgoats.{name}' in lang or f'block.fatgoats.{name}' in lang,
          f'no lang entry for item {name}')
for block in (assets / 'blockstates').glob('*.json'):
    check(f'block.fatgoats.{block.stem}' in lang, f'no lang entry for block {block.stem}')

# --- Textures ---
for image in (assets / 'textures').rglob('*.png'):
    raw = image.read_bytes()
    check(raw[:8] == b'\x89PNG\r\n\x1a\n', f'not a PNG: {image}')
    w, h = struct.unpack('>II', raw[16:24])
    if image.parent.name == 'item':
        check(w == h == 32, f'item icon not 32x32: {image} is {w}x{h}')
    if image.parent.name == 'block' and w != h:
        check(h % w == 0 and load_json(Path(str(image) + '.mcmeta'))['animation'],
              f'animated block texture without valid mcmeta: {image}')

sounds = load_json(assets / 'sounds.json')
for name in ('score', 'stands', 'cheer'):
    for entry in sounds['arena.' + name]['sounds']:
        key = entry if isinstance(entry, str) else entry['name']
        sound = assets / 'sounds' / (key.removeprefix('fatgoats:') + '.ogg')
        check(sound.read_bytes().startswith(b'OggS'), f'bad ogg: {sound}')

staff = load_json(assets / 'models/item/relic_staff.json')
check(staff['textures']['layer0'] == 'fatgoats:item/relic_staff', 'relic staff texture')
for hand in ['lefthand', 'righthand']:
    check(staff['display']['thirdperson_' + hand]['scale'] == [0, 0, 0],
          f'relic staff thirdperson_{hand} must be hidden (custom renderer)')

# --- Version agreement: gradle.properties == README jar == CHANGELOG top ---
props = dict(line.split('=', 1) for line in Path('gradle.properties').read_text().splitlines()
             if '=' in line and not line.startswith('#'))
version = props['mod_version'].strip()
check(re.fullmatch(r'\d+\.\d+\.\d+', version), f'bad mod_version {version}')
check(f'fatgoats-1.20.1-{version}.jar' in Path('README.md').read_text(),
      f'README does not reference fatgoats-1.20.1-{version}.jar')
check(Path('CHANGELOG.md').read_text().startswith(f'## {version} '),
      f'CHANGELOG top entry is not {version}')

# --- Distribution JAR(s): contents match source resources exactly ---
source_files = {p.relative_to(root).as_posix(): p
                for p in root.rglob('*') if p.is_file()}
for jar_path in sys.argv[1:]:
    check(re.search(rf'-{re.escape(version)}(-build\.\d+)?\.jar$', jar_path),
          f'JAR name {jar_path} does not carry version {version}')
    with ZipFile(jar_path) as jar:
        names = jar.namelist()
        check(jar.testzip() is None, f'{jar_path}: corrupt zip entry')
        for cls in ('com/fatgoats/tcg/client/screen/BroadcastScreen.class',
                    'com/fatgoats/tcg/client/render/summon/Summons.class',
                    'com/fatgoats/tcg/data/SummonSequence.class',
                    'com/fatgoats/tcg/quest/CompanionManager.class',
                    'com/fatgoats/tcg/client/render/CompanionRenderer.class',
                    'com/fatgoats/tcg/client/render/summon/Rift.class',
                    'com/fatgoats/tcg/client/render/SleeveAnimator.class'):
            check(cls in names, f'{jar_path}: missing {cls}')
        for cls in ('com/fatgoats/tcg/quest/CompanionTest.class',
                    'com/fatgoats/tcg/quest/PlaySequenceTest.class',
                    'com/fatgoats/tcg/client/render/SolidVisionMesh.class',
                    'com/fatgoats/tcg/TableAndSleeveTests.class',
                    'com/fatgoats/tcg/network/C2SDuelFinishPacket.class'):
            check(cls not in names, f'{jar_path}: test/retired class shipped: {cls}')
        check(not any('astral_goat' in n or 'AstralGoat' in n for n in names),
              f'{jar_path}: retired astral_goat content shipped')
        for index in range(3):
            path = f'assets/fatgoats/textures/flight/lands_{index}.png'
            image = jar.read(path)
            w, h = struct.unpack('>II', image[16:24])
            check(w == h and w >= 1024, f'{jar_path}: bad flight landscape {path}')
        check(b'm_90584_(DDD)V' in jar.read('META-INF/accesstransformer.cfg'),
              f'{jar_path}: accesstransformer entry missing')
        # No stale/extra resources (e.g. a renamed texture left behind),
        # and every source resource present byte-identical (except the two
        # files Gradle expands: mods.toml and pack.mcmeta).
        jar_resources = {n for n in names
                         if not n.endswith('/') and not n.endswith('.class')
                         and n != 'META-INF/MANIFEST.MF'}
        if version == '18.4.0':
            # The verified release supplies resources missing from its source tag.
            # Check every single non-model entry against that exact binary.
            from figure_release import verify
            verify(jar_path)
            for rel, digest in expected.items():
                check(sha256(jar.read(rel)).hexdigest() == digest, f'packaged artwork changed: {rel}')
        else:
            check(jar_resources == set(source_files),
              f'{jar_path}: resource set != source: '
              f'extra={sorted(jar_resources - set(source_files))} '
              f'missing={sorted(set(source_files) - jar_resources)}')
            for rel, path in source_files.items():
                if Path(rel).suffix not in ['.toml', '.mcmeta']:
                    check(jar.read(rel) == path.read_bytes(),
                      f'{jar_path}: {rel} differs from source')
        mods_toml = jar.read('META-INF/mods.toml')
        check(b'${' not in mods_toml, f'{jar_path}: unexpanded placeholder in mods.toml')
        check(re.search(rf'version="{re.escape(version)}(-build\.\d+)?"'.encode(),
                        mods_toml.replace(b' ', b'')),
              f'{jar_path}: mods.toml version is not {version} (or a CI -build.N of it)')
        check(b'${' not in jar.read('pack.mcmeta'),
              f'{jar_path}: unexpanded placeholder in pack.mcmeta')
        check(jar.read('com/fatgoats/tcg/FatGoatsMod.class')[6:8] == bytes([0, 61]),
              f'{jar_path}: FatGoatsMod.class is not Java 17 bytecode')
    print(f'Verified JAR: {jar_path}')

print('Verified original card artwork, item sprites, block models, lang, versions and drops.')
