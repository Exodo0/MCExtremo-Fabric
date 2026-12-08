#!/usr/bin/env python3
"""Rebuild the small, editable vanilla NBT modules used by Trial arenas (Java 1.20.4).
No external libraries. Blocks are local coordinates; templates contain no entities or loot.
"""
from pathlib import Path
import gzip
import struct

OUTPUT = Path(__file__).resolve().parents[1] / 'src/main/resources/data/mcextremo/structures/trial'


def string(value):
    data = value.encode('utf-8')
    return struct.pack('>H', len(data)) + data


def tag(name, value):
    kind, payload = value
    return bytes([kind]) + string(name) + payload


def integer(value):
    return 3, struct.pack('>i', value)


def text(value):
    return 8, string(value)


def compound(values):
    return 10, b''.join(tag(k, v) for k, v in values.items()) + b'\0'


def sequence(kind, values):
    return 9, bytes([kind]) + struct.pack('>i', len(values)) + b''.join(v[1] for v in values)


def vector(values):
    return sequence(3, [integer(v) for v in values])


def save(name, size, blocks):
    palette = sorted(set(blocks.values()))
    root = compound({
        'DataVersion': integer(3700),
        'size': vector(size),
        'palette': sequence(10, [compound({'Name': text('minecraft:' + block)}) for block in palette]),
        'blocks': sequence(10, [compound({'pos': vector(pos), 'state': integer(palette.index(block))})
                                for pos, block in sorted(blocks.items(), key=lambda entry: (entry[0][1], entry[0][0], entry[0][2]))]),
        'entities': sequence(10, []),
    })
    assert all(0 <= pos[i] < size[i] for pos in blocks for i in range(3))
    OUTPUT.mkdir(parents=True, exist_ok=True)
    (OUTPUT / (name + '.nbt')).write_bytes(gzip.compress(tag('', root), mtime=0))
    print(name, size, len(blocks), 'blocks')


def pylon():
    blocks = {}
    for x in range(5):
        for z in range(5):
            blocks[x, 0, z] = 'polished_deepslate'
            if 0 < x < 4 and 0 < z < 4:
                blocks[x, 1, z] = 'chiseled_deepslate'
    for y in range(2, 9):
        blocks[2, y, 2] = 'crying_obsidian' if y % 3 == 0 else 'obsidian'
        if y < 5:
            for x, z in ((1, 2), (3, 2), (2, 1), (2, 3)):
                blocks[x, y, z] = 'polished_blackstone_bricks'
    for x, z in ((1, 2), (3, 2), (2, 1), (2, 3)):
        blocks[x, 8, z] = 'amethyst_block'
    blocks[2, 9, 2] = 'sea_lantern'
    blocks[2, 10, 2] = 'amethyst_block'
    blocks[2, 11, 2] = 'end_rod'
    return blocks


def gateway():
    blocks = {}
    for x in range(11):
        for z in range(5):
            blocks[x, 0, z] = 'polished_deepslate'
    for x in (1, 2, 8, 9):
        for z in (1, 2, 3):
            for y in range(1, 8):
                blocks[x, y, z] = 'crying_obsidian' if y == 4 else 'polished_blackstone_bricks'
    for x in range(1, 10):
        for z in range(1, 4):
            blocks[x, 8, z] = 'chiseled_polished_blackstone'
    for x in range(2, 9):
        blocks[x, 9, 2] = 'amethyst_block' if x % 2 == 0 else 'polished_blackstone_bricks'
    blocks[5, 7, 2] = 'sea_lantern'
    return blocks


def cover():
    blocks = {}
    for x in range(7):
        for z in range(3):
            blocks[x, 0, z] = 'polished_deepslate'
            if z == 1:
                blocks[x, 1, z] = 'deepslate_bricks'
                if x in (0, 1, 5, 6): blocks[x, 2, z] = 'chiseled_deepslate'
    blocks[0, 2, 1] = blocks[6, 2, 1] = 'sea_lantern'
    return blocks


if __name__ == '__main__':
    save('resonance_pylon', [5, 12, 5], pylon())
    save('processional_gate', [11, 10, 5], gateway())
    save('broken_barricade', [7, 3, 3], cover())
