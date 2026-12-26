"""Rebuild the offline desktop catalog from the public Android assets."""
from pathlib import Path
import json, shutil, struct, re, sys
root=Path(__file__).resolve().parent
src=Path(sys.argv[1]) if len(sys.argv)>1 else root.parent
web=root/'web'/'content'
web.mkdir(parents=True,exist_ok=True)
def load(p): return json.loads((src/p).read_text('utf-8-sig'))
def save(name,v): (web/name).write_text(json.dumps(v,ensure_ascii=False,separators=(',',':')),'utf-8')
def text(p): return (src/p).read_text('utf-8-sig')
# Use the same first 44 font IDs as the public Android build.
fonts=load('tool/fonts.json')[:44]
assert len(fonts)==44 and fonts[-1]['name']=='Parastoo'
(web/'fonts').mkdir(exist_ok=True)
for font in fonts:
    for key in ('file','license'):
        shutil.copyfile(src/'assets'/'fonts'/font[key],web/'fonts'/font[key])
save('fonts.json',fonts)
for name in ['stock','artwork','tiles','symbols']:
    shutil.copytree(src/'assets'/name,web/name,dirs_exist_ok=True)
for file in ['nidec.png','parts.json','roll.png']:
    shutil.copyfile(src/'assets'/file,web/file)
for file in ['templates','symbols','artwork']:
    save(file+'.json',load('tests/fixtures/'+file+'.json'))
save('fa.json',dict(re.findall(r'^\s*\("([^"]+)" "([^"]+)"\)',text('app/persian.moi'),re.M)))
save('keywords.json',{m[0]:m[1]+' '+m[2] for m in re.findall(r'#\("([^"]+)" "([^"]+)" "([^"]+)" \d+',text('app/parts.moi'))})
print('Loaded',len(load('tests/fixtures/templates.json')),'designs and',len(fonts),'fonts')
