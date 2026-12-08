"""Generate complete Korean resources without changing serialized preference values."""
from pathlib import Path
import xml.etree.ElementTree as ET
import re, collections, json

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'app/src/main/res'
TOOLS = ROOT / 'tools'

def mapping(name):
    pairs = [line.split('=', 1) for line in (TOOLS/name).read_text(encoding='utf-8').splitlines() if line and not line.startswith('#')]
    keys = [pair[0] for pair in pairs]
    assert len(keys) == len(set(keys)), 'Duplicate translation keys'
    return dict(pairs)

strings = mapping('korean-strings.txt')
arrays = {key: value.split('|') for key, value in mapping('korean-arrays.txt').items()}
sources = [RES/'values/strings.xml', RES/'values/y700.xml']
out = ET.Element('resources')
missing = []
translated = collections.Counter()
for path in sources:
    for entry in ET.parse(path).getroot():
        name = entry.get('name')
        if entry.tag == 'string' and entry.get('translatable') != 'false':
            if name not in strings:
                missing.append((name, ''.join(entry.itertext())))
                continue
            value = strings[name]
            if '<b>' in value:
                result = ET.fromstring(f'<string name="{name}">{value}</string>')
            else:
                result = ET.Element('string', {'name': name})
                result.text = value
            out.append(result)
            translated['strings'] += 1
        elif entry.tag == 'string-array':
            values = arrays.get(name)
            if values is None:
                missing.append((name, [e.text for e in entry]))
                continue
            assert len(values) == len(entry), f'Array size changed: {name}'
            result = ET.SubElement(out, 'string-array', {'name': name})
            for value in values:
                ET.SubElement(result, 'item').text = value
            translated['arrays'] += 1
            translated['array_items'] += len(values)
        elif entry.tag == 'plurals':
            result = ET.SubElement(out, 'plurals', {'name': name})
            phrase = '%d개 업적 획득' if name == 'retroachievements_pending_achievement_unlocks' else '%d개 순위표 기록'
            for original in entry:
                ET.SubElement(result, 'item', {'quantity': original.get('quantity')}).text = phrase
            translated['plurals'] += 1
if missing:
    print(json.dumps({'missing': missing}, ensure_ascii=False, indent=2))
    raise SystemExit(1)
target = RES/'values-ko/strings.xml'
target.parent.mkdir(parents=True, exist_ok=True)
ET.indent(out)
ET.ElementTree(out).write(target, encoding='utf-8', xml_declaration=True)
print(json.dumps(dict(translated), ensure_ascii=False))
