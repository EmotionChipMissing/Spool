"""Assemble the shared renderer and UI smoke tour under an isolated test id."""
from pathlib import Path
import re, json, shutil
base=Path(__file__).resolve().parents[1]
out=base/'.local/PixelProof'
out.mkdir(parents=True,exist_ok=True)
for path in ('app','assets','vendor','tool','shaders'):
    shutil.copytree(base/path,out/path,dirs_exist_ok=True)
for file in ('icon.png', 'icon.ico', '.moi-version'):
    shutil.copy2(base/file,out/file)
meta=json.loads((base/'moi.json').read_text('utf8'))
meta.update(id='studio.spool.proof',name='Spool verification')
(out/'moi.json').write_text(json.dumps(meta),'utf8')
src=(base/'verification/main.moi').read_text('utf8').split('(defevent next')[0]
src=src.replace('(import','(import spool-host:host (open app/screen) (open app/workshop) (open app/shortcuts)')
tests=(base/'tests/screenshots/main.moi').read_text('utf8')
def form(text):
    d=0
    quote=False
    for i,c in enumerate(text):
        if c=='"' and text[i-1]!='\\':quote=not quote
        if quote: continue
        if c in '([{': d+=1
        if c in ')]}': d-=1
        if d==0:return text[:i+1]
    raise ValueError(text[:80])
src+='\n'.join(form(tests[m.start():]) for m in re.finditer(r'^\(def ',tests,re.M))
src=src.replace('"00:00:00:00:00:01"','"00:00:00:00:00:01" #t "M220"')
src+='\n(def cases (list\n'
for m in re.finditer(r'\((capture|pixel|buttons) "',tests):
    value=form(tests[m.start():])
    if '"desktop-' in value:
        continue
    if '"round-rulers"' in value:
        value='(pixel "round-rulers" (Studio-update edit {.stock \'#(40 40 #t) .doc (mk \'#(40 40 #t)) .grid #t .rulers #t}))'
    value=re.sub(r' \d+ \d+\)$',')',value)
    src+=re.sub(r'^\(\w+ ','(vector ',value)+'\n'
src+='))\n'
src=src.replace('"selected-layer" s)', '"selected-layer" (update edit (list :pick 1)))')
src+=(base/'verification/tour.inc').read_text('utf8')
(out/'main.moi').write_text(src,'utf8')
