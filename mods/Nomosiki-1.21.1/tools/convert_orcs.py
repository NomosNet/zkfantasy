"""Run after changing the original, unpainted orc Blockbench models."""
import json
from convert_elves import ASSETS, ROOT, convert
from convert_figura_bbmodel import write_json

for name, source in [('cyclops', 'cyclops/Moss_Thunder'), ('goblin_spider', 'goblin-spider/Silkstep')]:
    path = ROOT.parents[1] / 'idea/concepts/orcs' / (source + '.bbmodel')
    convert(name, path, emissive=False)
    # Preserve step transitions (the rock disappears on frame 46, not gradually).
    out = ASSETS / f'animations/{name}.animation.json'
    data = json.loads(out.read_text())
    for clip in json.loads(path.read_text(encoding='utf-8'))['animations']:
        for track in clip['animators'].values():
            for channel in ('scale', 'position', 'rotation'):
                keys = sorted((k for k in track['keyframes'] if k['channel'] == channel), key=lambda k:k['time'])
                for a, b in zip(keys, keys[1:]):
                    if a.get('interpolation') != 'step':
                        continue
                    frames = data['animations'][clip['name']]['bones'][track['name']][channel]
                    frames[str(round(b['time'] - .001, 4))] = frames[str(float(a['time']))]
                    data['animations'][clip['name']]['bones'][track['name']][channel] = dict(sorted(frames.items(), key=lambda pair:float(pair[0])))
    write_json(out, data)
