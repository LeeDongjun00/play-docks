"""Generate sharp, background-free utility glyphs for the physical keycaps."""
from pathlib import Path

res = Path(__file__).resolve().parents[1]/'app/src/main/res/drawable'
icons = {
    'pause': [('M6,4h4v16H6z M14,4h4v16h-4z', False)],
    'fast_forward': [('M4,5l8,7l-8,7z M12,5l8,7l-8,7z', False)],
    'rewind': [('M20,5l-8,7l8,7z M12,5l-8,7l8,7z', False)],
    'microphone': [('M9,5a3,3 0,0 1,6,0v7a3,3 0,0 1,-6,0z', False), ('M6,10v2a6,6 0,0 0,12,0v-2 M12,18v4 M8,22h8', True)],
    'touch': [('M8,13V5a2,2 0,0 1,4,0v6l2,-1l6,3v6l-3,3H10l-6,-7a2,2 0,0 1,3,-2l1,1z', True)],
    'reset': [('M19,8a8,8 0,1 0,1,8', True), ('M19,2v7h-7z', False)],
    'swap_screens': [('M4,7h15 M15,3l4,4l-4,4 M20,17H5 M9,13l-4,4l4,4', True)],
    'quick_save': [('M12,3v12 M7,10l5,5l5,-5 M4,17v4h16v-4', True)],
    'quick_load': [('M12,15V3 M7,8l5,-5l5,5 M4,17v4h16v-4', True)],
    'toggle_lid': [('M4,3h16v7H4z M4,14h16v7H4z M8,12h8', True)],
}
for base in ('fast_forward', 'microphone', 'touch'):
    icons[base+'_disabled'] = icons[base] + [('M3,3l18,18', True)]
for name, paths in icons.items():
    body = ['<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">']
    for path, stroke in paths:
        attrs = 'android:fillColor="@android:color/transparent" android:strokeColor="#E4EDF5" android:strokeWidth="1.8" android:strokeLineCap="round" android:strokeLineJoin="round"' if stroke else 'android:fillColor="#E4EDF5"'
        body.append(f'    <path {attrs} android:pathData="{path}" />')
    body.append('</vector>')
    (res/f'y700_button_{name}.xml').write_text('\n'.join(body)+'\n', encoding='utf-8')
print(f'Generated {len(icons)} vector glyphs')
