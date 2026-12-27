"""Create a detached Moi transport test. No services are mounted or started."""
from pathlib import Path
import shutil
base = Path(__file__).resolve().parents[1]
out = base/'.local/Transport'
out.mkdir(exist_ok=True, parents=True)
for path in ('app','vendor'):
    shutil.copytree(base/path, out/path, dirs_exist_ok=True)
shutil.copy2(base/'moi.json',out/'moi.json')
shutil.copy2(base/'icon.png',out/'icon.png')
source=(base/'app/radio.moi').read_text('utf8')
source=source.replace('(export radio-page','(export reading radio-page')
for op in ('ble/connect!', 'ble/scan!', 'ble/disconnect!', 'ble/write!', 'ble/subscribe!', 'view/service-command!'):
    assert '('+op+' ' in source
    source=source.replace('('+op+' ', '(capture "'+op+'" ')
source=source.replace('(print-raster page adjust)', '(sample-raster model)')
source=source.replace('  (def api #f)', '''
  (defn reading [] (vector sequence-id last-operation last-bytes))
  (def sequence-id 0)
  (def last-operation "")
  (def last-bytes #vu8())
  (defn capture [op & args]
    (set! sequence-id (+ sequence-id 1))
    (set! last-operation op)
    (set! last-bytes (find bytevector? args))
    sequence-id)
  (defn sample-raster [profile]
    (let* [a (brother? profile) w (if a 425 384) h (if a 85 80)
           rgba (make-bytevector (* w h 4) 255)]
      (bytevector-copy! #vu8(0 0 0 255) 0 rgba (* 4 (+ (* w 20) 20)) 4)
      (vector #f (thermal-raster profile rgba w h 160 #f))))
  (def api #f)''')
(out/'app/radio.moi').write_text(source,'utf8')
shutil.copy2(base/'verification/transport.inc', out/'main.moi')
