#!/usr/bin/env python3
"""Validate Trial NBT, Geo rigs, animations and emissive metadata without launching Minecraft."""
from pathlib import Path
import gzip
import io
import json
import struct

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'


def read_nbt(stream, kind):
    def number(fmt):
        return struct.unpack('>' + fmt, stream.read(struct.calcsize(fmt)))[0]
    def string():
        return stream.read(number('H')).decode('utf-8')
    if kind == 3:
        return number('i')
    if kind == 8:
        return string()
    if kind == 9:
        subtype, count = number('B'), number('i')
        assert 0 <= count <= 100000, 'unbounded NBT list'
        return [read_nbt(stream, subtype) for _ in range(count)]
    if kind == 10:
        result = {}
        while (subtype := number('B')):
            key = string()
            result[key] = read_nbt(stream, subtype)
        return result
    raise ValueError(f'Unexpected NBT tag {kind}')


def structures():
    for path in sorted((ROOT / 'data/mcextremo/structures/trial').glob('*.nbt')):
        stream = io.BytesIO(gzip.decompress(path.read_bytes()))
        assert stream.read(3) == b'\x0a\0\0', f'{path}: expected unnamed compound'
        data = read_nbt(stream, 10)
        assert data['DataVersion'] == 3700
        assert all(1 <= value <= 16 for value in data['size'])
        assert data['blocks'] and not data['entities']
        positions = set()
        for block in data['blocks']:
            pos = tuple(block['pos'])
            assert pos not in positions, f'{path}: duplicate position {pos}'
            positions.add(pos)
            assert all(0 <= value < limit for value, limit in zip(pos, data['size']))
            assert 0 <= block['state'] < len(data['palette'])
        # Gates must retain a 5-wide, 6-high, 3-deep opening.
        if path.stem == 'processional_gate':
            assert all((x, y, z) not in positions for x in range(3, 8) for y in range(1, 7) for z in range(1, 4))
        print(path.stem, len(positions), 'blocks, valid native NBT')


def models():
    base = ROOT / 'assets/mcextremo'
    for path in sorted((base / 'geo').glob('*.geo.json')):
        model = json.loads(path.read_text())['minecraft:geometry'][0]
        bones = model['bones']
        names = {bone['name'] for bone in bones}
        assert len(names) == len(bones), f'{path}: duplicate bones'
        for bone in bones:
            assert 'parent' not in bone or bone['parent'] in names
            visited, parent = {bone['name']}, bone.get('parent')
            while parent:
                assert parent not in visited, f'{path}: bone cycle'
                visited.add(parent)
                parent = next(b.get('parent') for b in bones if b['name'] == parent)
            for cube in bone.get('cubes', []):
                assert all(v > 0 for v in cube['size']), f'{path}: zero-size cube'
        name = path.name.replace('.geo.json', '')
        animations = json.loads((base / f'animations/{name}.animation.json').read_text())['animations']
        for animation in animations.values():
            assert set(animation.get('bones', {})) <= names, f'{path}: animation targets a missing bone'
        # Per-face UVs must remain inside their atlas, including negative mirrored sizes.
        tw, th = model['description']['texture_width'], model['description']['texture_height']
        for bone in bones:
            for cube in bone.get('cubes', []):
                uv = cube.get('uv')
                if isinstance(uv, dict):
                    for face in uv.values():
                        x, y = face['uv']
                        w, h = face['uv_size']
                        assert 0 <= min(x, x + w) <= max(x, x + w) <= tw, f'{path}: UV x outside atlas'
                        assert 0 <= min(y, y + h) <= max(y, y + h) <= th, f'{path}: UV y outside atlas'
        texture = base / f'textures/entity/{name}.png'
        width, height = struct.unpack('>II', texture.read_bytes()[16:24])
        assert (width, height) == (model['description']['texture_width'], model['description']['texture_height'])
        meta = json.loads(texture.with_suffix('.png.mcmeta').read_text())
        for section in meta['glowsections']['sections']:
            assert 0 <= section['x1'] <= section['x2'] < width
            assert 0 <= section['y1'] <= section['y2'] < height
        print(name, len(bones), 'bones, animation references and emissive bounds valid')


if __name__ == '__main__':
    structures()
    models()
