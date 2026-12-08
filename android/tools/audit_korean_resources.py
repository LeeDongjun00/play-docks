from pathlib import Path
import xml.etree.ElementTree as ET
import re, collections, json

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT/'app/src/main/res'
defaults = {}
for source in [RES/'values/strings.xml', RES/'values/y700.xml']:
    defaults.update({(e.tag,e.get('name')): e for e in ET.parse(source).getroot() if e.get('translatable') != 'false'})
ko = {(e.tag,e.get('name')): e for e in ET.parse(RES/'values-ko/strings.xml').getroot()}
assert set(defaults) == set(ko), f'Missing or unexpected resources: {set(defaults)^set(ko)}'
pattern = re.compile(r'%(?:\d+\$)?[-#+ 0,(]*(?:\d+)?(?:\.\d+)?[a-zA-Z%]')
def placeholders(text):
    return collections.Counter(p for p in pattern.findall(text) if p != '%%')
count = 0
for key, original in defaults.items():
    translated = ko[key]
    assert ''.join(translated.itertext()).strip(), key
    assert placeholders(''.join(original.itertext())) == placeholders(''.join(translated.itertext())), f'Format mismatch: {key}'
    if original.tag == 'string-array':
        assert len(original) == len(translated), key
        for a,b in zip(original,translated):
            if (a.text or '').startswith('@'): assert a.text == b.text, key
    if original.tag == 'plurals':
        assert [e.get('quantity') for e in original] == [e.get('quantity') for e in translated], key
    count += 1

assert (ko['string','completed_achievements'].find('b')) is not None
print(json.dumps({'resources_checked':count,'strings':sum(k[0]=='string' for k in ko),'arrays':sum(k[0]=='string-array' for k in ko),'plurals':sum(k[0]=='plurals' for k in ko),'missing':0,'format_mismatches':0},ensure_ascii=False))
